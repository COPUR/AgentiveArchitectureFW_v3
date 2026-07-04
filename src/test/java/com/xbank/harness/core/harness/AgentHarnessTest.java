package com.xbank.harness.core.harness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.core.memory.MemoryManager;
import com.xbank.harness.context.application.port.out.ContextToolPolicyPort;
import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;
import com.xbank.harness.context.domain.ContextPolicyDecision;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AgentHarnessTest {

    @Test
    public void testManagedHarnessDynamicSequencing() throws Exception {
        ToolDefinition mockTool = mockTool("MOCK_RESULT");
        LlmProvider mockProvider = toolThenFinalProvider();
        boolean[] hookCalled = {false};
        HarnessLifecycleHooks mockHook = new HarnessLifecycleHooks() {
            @Override
            public void beforeToolCall(ToolDefinition tool, JsonNode input) { hookCalled[0] = true; }
            @Override
            public void afterToolCall(ToolDefinition tool, String result) { }
        };

        InMemoryMemoryManager memoryManager = new InMemoryMemoryManager();
        String sessionId = "test-session-" + System.currentTimeMillis();
        ContextToolPolicyPort unexpectedPolicyPort = request -> {
            throw new AssertionError("Policy port should not be called when no context profile is supplied.");
        };

        AgentHarness harness = new AgentHarness(mockProvider, List.of(mockTool), List.of(mockHook), memoryManager, unexpectedPolicyPort);

        AgentConfiguration config = basicConfig();

        String result = harness.executeTask(sessionId, config, "Do something");

        assertEquals("Final Task Complete", result);
        assertTrue(hookCalled[0], "Lifecycle hook should be triggered");
        assertFalse(config.hasContextProfile(), "No context profile should preserve legacy execution mode");

        String savedContext = memoryManager.loadContext(sessionId);
        assertTrue(savedContext.contains("Do something"));
        assertTrue(savedContext.contains("MOCK_RESULT"));
        assertTrue(savedContext.contains("Final Task Complete"));
    }

    @Test
    public void executeTaskAllowsContextProfileWhenPolicyPasses() throws Exception {
        ToolDefinition mockTool = mockTool("MOCK_RESULT");
        AtomicReference<AgentHarnessExecutionContext> beforeContext = new AtomicReference<>();
        HarnessLifecycleHooks hook = new HarnessLifecycleHooks() {
            @Override
            public void beforeToolCall(AgentHarnessExecutionContext context, ToolDefinition tool, JsonNode input) {
                beforeContext.set(context);
            }

            @Override
            public void beforeToolCall(ToolDefinition tool, JsonNode input) {
            }

            @Override
            public void afterToolCall(ToolDefinition tool, String result) {
            }
        };

        ContextToolPolicyPort policyPort = request -> ContextToolPolicyResult.allowed(
                request.getContextProfileId(),
                "Profile permits mock tool.",
                List.of("evidence-pack://opf/context-profile-123"));

        InMemoryMemoryManager memoryManager = new InMemoryMemoryManager();
        AgentHarness harness = new AgentHarness(toolThenFinalProvider(), List.of(mockTool), List.of(hook), memoryManager, policyPort);
        AgentConfiguration config = basicConfig();
        config.setContextProfileId("context-profile-123");

        String result = harness.executeTask("ctx-pass-session", config, "Do something with ECA");

        assertEquals("Final Task Complete", result);
        assertEquals(ContextPolicyDecision.ALLOW, config.getPolicyCheckResult().getDecision());
        assertTrue(config.getEvidencePackReferences().contains("evidence-pack://opf/context-profile-123"));
        assertEquals("context-profile-123", beforeContext.get().getContextProfileId());
        assertEquals(ContextPolicyDecision.ALLOW, beforeContext.get().getPolicyCheckResult().getDecision());
        assertTrue(memoryManager.loadContext("ctx-pass-session").contains("Context policy ALLOW"));
    }

    @Test
    public void executeTaskBlocksContextProfileWhenPolicyFails() throws Exception {
        AtomicBoolean toolExecuted = new AtomicBoolean(false);
        ToolDefinition mockTool = new ToolDefinition() {
            @Override
            public String getName() { return "mock_tool"; }
            @Override
            public String getDescription() { return "A mock tool."; }
            @Override
            public String getInputSchema() { return "{}"; }
            @Override
            public String execute(JsonNode input) {
                toolExecuted.set(true);
                return "MOCK_RESULT";
            }
        };

        ContextToolPolicyPort policyPort = request -> ContextToolPolicyResult.denied(
                request.getContextProfileId(),
                "Profile does not permit mock tool.",
                List.of("evidence-pack://opf/deny"));

        InMemoryMemoryManager memoryManager = new InMemoryMemoryManager();
        AgentHarness harness = new AgentHarness(toolThenFinalProvider(), List.of(mockTool), List.of(), memoryManager, policyPort);
        AgentConfiguration config = basicConfig();
        config.setContextProfileId("restricted-profile");

        String result = harness.executeTask("ctx-deny-session", config, "Do something with restricted ECA");

        assertEquals("Task blocked by context policy for profile restricted-profile: Profile does not permit mock tool.", result);
        assertFalse(toolExecuted.get(), "Denied context policy should stop tool execution");
        assertEquals(ContextPolicyDecision.DENY, config.getPolicyCheckResult().getDecision());
        assertTrue(config.getEvidencePackReferences().contains("evidence-pack://opf/deny"));
        assertTrue(memoryManager.loadContext("ctx-deny-session").contains("Task blocked by context policy"));
    }

    private ToolDefinition mockTool(String result) {
        return new ToolDefinition() {
            @Override
            public String getName() { return "mock_tool"; }
            @Override
            public String getDescription() { return "A mock tool."; }
            @Override
            public String getInputSchema() { return "{}"; }
            @Override
            public String execute(JsonNode input) { return result; }
        };
    }

    private LlmProvider toolThenFinalProvider() {
        return (systemPrompt, userPrompt, tools) -> {
            if (userPrompt.contains("MOCK_RESULT")) {
                return new LlmProvider.ModelResponse(false, null, null, "Final Task Complete");
            }
            ObjectMapper mapper = new ObjectMapper();
            return new LlmProvider.ModelResponse(true, "mock_tool", mapper.createObjectNode(), null);
        };
    }

    private AgentConfiguration basicConfig() {
        AgentConfiguration config = new AgentConfiguration();
        config.setAgentId("test-agent");
        config.setSystemPrompt("System Config Prompt");
        config.setEnabledTools(List.of("mock_tool"));
        config.setPermissions(List.of("RUN_MOCK_TOOL"));
        return config;
    }

    private static class InMemoryMemoryManager implements MemoryManager {
        private final Map<String, String> contexts = new HashMap<>();

        @Override
        public String loadContext(String sessionId) {
            return contexts.getOrDefault(sessionId, "");
        }

        @Override
        public void saveContext(String sessionId, String context) {
            contexts.put(sessionId, context);
        }
    }
}
