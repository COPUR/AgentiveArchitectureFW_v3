package com.xbank.harness.core.harness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.core.economy.AiEconomyLedger;
import com.xbank.harness.core.economy.PromptContextCompiler;
import com.xbank.harness.core.economy.TokenEstimator;
import com.xbank.harness.core.memory.MemoryManager;
import com.xbank.harness.context.application.port.out.ContextToolPolicyPort;
import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;
import com.xbank.harness.context.domain.ContextPolicyDecision;
import com.xbank.harness.observability.EpochTimestamp;
import com.xbank.harness.observability.W3cTraceContext;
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
        String sessionId = "test-session-" + EpochTimestamp.now().epochMillis();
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

    @Test
    public void executeTaskRoutesThroughSelectedModelProfile() throws Exception {
        ToolDefinition mockTool = mockTool("MOCK_RESULT");
        AtomicReference<String> selectedProfileId = new AtomicReference<>();
        LlmProvider provider = new LlmProvider() {
            @Override
            public ModelResponse invoke(String systemPrompt, String userPrompt, List<ToolDefinition> tools) {
                throw new AssertionError("Harness should invoke the model-profile-aware provider path.");
            }

            @Override
            public ModelResponse invoke(String systemPrompt, String userPrompt, List<ToolDefinition> tools, LlmModelProfile modelProfile) {
                selectedProfileId.set(modelProfile.getProfileId());
                if (userPrompt.contains("MOCK_RESULT")) {
                    return new ModelResponse(false, null, null, "Final Task Complete");
                }
                ObjectMapper mapper = new ObjectMapper();
                return new ModelResponse(true, "mock_tool", mapper.createObjectNode(), null);
            }
        };

        LlmModelProfile profile = modelProfile("regulated-fast", 0.8, 0.8, 0.05, 700, 32768);
        InMemoryMemoryManager memoryManager = new InMemoryMemoryManager();
        AgentHarness harness = new AgentHarness(
                provider,
                List.of(mockTool),
                List.of(),
                memoryManager,
                new AllowAllPolicyPort(),
                ModelSelector.withProfiles(List.of(profile)));

        AgentConfiguration config = basicConfig();
        config.setRequiredModelCapabilities(List.of("regulated-architecture", "tool-calling"));

        String result = harness.executeTask("model-route-session", config, "Do model-routed work");

        assertEquals("Final Task Complete", result);
        assertEquals("regulated-fast", selectedProfileId.get());
        assertEquals("regulated-fast", config.getSelectedModelProfileId());
        assertTrue(config.getSelectedModelReason().contains("Automated model route"));
        assertTrue(memoryManager.loadContext("model-route-session").contains("Model route"));
    }

    @Test
    public void executeTaskBlocksModelCallWhenEconomyBudgetIsExceeded() {
        ToolDefinition mockTool = mockTool("MOCK_RESULT");
        AtomicBoolean providerCalled = new AtomicBoolean(false);
        LlmProvider provider = (systemPrompt, userPrompt, tools) -> {
            providerCalled.set(true);
            return new LlmProvider.ModelResponse(false, null, null, "Should not be called");
        };

        TokenEstimator tokenEstimator = new TokenEstimator();
        AiEconomyLedger ledger = new AiEconomyLedger();
        LlmModelProfile expensiveProfile = modelProfile("frontier-expensive", 0.96, 0.95, 5.00, 1200, 32768);
        InMemoryMemoryManager memoryManager = new InMemoryMemoryManager();
        AgentHarness harness = new AgentHarness(
                provider,
                List.of(mockTool),
                List.of(),
                memoryManager,
                new AllowAllPolicyPort(),
                ModelSelector.withProfiles(List.of(expensiveProfile)),
                tokenEstimator,
                new PromptContextCompiler(tokenEstimator),
                ledger);

        AgentConfiguration config = basicConfig();
        config.setRequiredModelCapabilities(List.of("regulated-architecture", "tool-calling"));
        config.setWorkItemReference("EA-777");
        config.setMaxOutputTokens(1000);
        config.setMaxEstimatedCostUsd(0.001);

        String result = harness.executeTask("economy-budget-session", config, "Draft architecture decision.");

        assertTrue(result.contains("Task blocked: estimated AI cost USD"));
        assertFalse(providerCalled.get(), "Budget gate should stop the model provider call.");
        assertEquals(1, ledger.snapshot().size());
        assertEquals("MODEL_BUDGET_BLOCK", ledger.snapshot().get(0).getOperation());
        assertEquals("EA-777", ledger.snapshot().get(0).getWorkItemReference());
        assertTrue(memoryManager.loadContext("economy-budget-session").contains("Task blocked"));
    }

    @Test
    public void executeTaskPropagatesW3cTraceContextAndEpochLedgerFields() {
        ToolDefinition mockTool = mockTool("MOCK_RESULT");
        AtomicReference<W3cTraceContext> propagatedTraceContext = new AtomicReference<>();
        LlmProvider provider = new LlmProvider() {
            @Override
            public ModelResponse invoke(String systemPrompt, String userPrompt, List<ToolDefinition> tools) {
                throw new AssertionError("Harness should invoke the trace-aware provider path.");
            }

            @Override
            public ModelResponse invoke(String systemPrompt, String userPrompt, List<ToolDefinition> tools,
                                        LlmModelProfile modelProfile, W3cTraceContext traceContext) {
                propagatedTraceContext.set(traceContext);
                return new ModelResponse(false, null, null, "Trace complete");
            }
        };

        TokenEstimator tokenEstimator = new TokenEstimator();
        AiEconomyLedger ledger = new AiEconomyLedger();
        InMemoryMemoryManager memoryManager = new InMemoryMemoryManager();
        AgentHarness harness = new AgentHarness(
                provider,
                List.of(mockTool),
                List.of(),
                memoryManager,
                new AllowAllPolicyPort(),
                ModelSelector.withProfiles(List.of(modelProfile("trace-model", 0.8, 0.8, 0.02, 700, 32768))),
                tokenEstimator,
                new PromptContextCompiler(tokenEstimator),
                ledger);
        AgentConfiguration config = basicConfig();
        config.setRequiredModelCapabilities(List.of("regulated-architecture", "tool-calling"));
        config.setTraceparent("00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01");

        String result = harness.executeTask("trace-session", config, "Trace this task");

        assertEquals("Trace complete", result);
        assertEquals("0af7651916cd43dd8448eb211c80319c", propagatedTraceContext.get().traceId());
        assertTrue(ledger.snapshot().get(0).getTimestampEpochMillis() > 0);
        assertEquals("0af7651916cd43dd8448eb211c80319c", ledger.snapshot().get(0).getTraceId());
        assertTrue(config.getStartedEpochMillis() > 0);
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

    private LlmModelProfile modelProfile(String id, double quality, double benchmark, double cost, long latency, int contextWindow) {
        LlmModelProfile profile = new LlmModelProfile();
        profile.setProfileId(id);
        profile.setProvider("openai-compatible");
        profile.setEndpointUrl("http://localhost:1/v1/chat/completions");
        profile.setApiKey("test-key");
        profile.setModelName(id + "-model");
        profile.setCapabilities(List.of("regulated-architecture", "tool-calling", "structured-output"));
        profile.setQualityScore(quality);
        profile.setBenchmarkScore(benchmark);
        profile.setCostPer1kTokensUsd(cost);
        profile.setAverageLatencyMs(latency);
        profile.setContextWindowTokens(contextWindow);
        return profile;
    }

    private static class AllowAllPolicyPort implements ContextToolPolicyPort {
        @Override
        public ContextToolPolicyResult checkToolCall(com.xbank.harness.context.application.port.out.ContextToolPolicyRequest request) {
            return ContextToolPolicyResult.allowed(request.getContextProfileId(), "allowed", List.of());
        }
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
