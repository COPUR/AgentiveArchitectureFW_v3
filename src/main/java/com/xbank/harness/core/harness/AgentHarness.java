package com.xbank.harness.core.harness;

import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.core.memory.MemoryManager;
import com.xbank.harness.context.application.port.out.ContextToolPolicyPort;
import com.xbank.harness.context.application.port.out.ContextToolPolicyRequest;
import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;
import com.xbank.harness.context.application.service.AllowAllContextToolPolicyPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The core Agent Harness that acts as the control layer between the model and the real world.
 * Enforces dynamic sequencing instead of hardcoding execution flows.
 */
@Component
public class AgentHarness {
    
    private final LlmProvider llmProvider;
    private final List<HarnessLifecycleHooks> lifecycleHooks;
    private final Map<String, ToolDefinition> toolsByName;
    private final List<ToolDefinition> allTools;
    private final MemoryManager memoryManager;
    private final ContextToolPolicyPort contextPolicyPort;

    @Autowired
    public AgentHarness(LlmProvider llmProvider, List<ToolDefinition> tools, List<HarnessLifecycleHooks> lifecycleHooks,
                        MemoryManager memoryManager, ContextToolPolicyPort contextPolicyPort) {
        this.llmProvider = llmProvider;
        this.allTools = tools;
        this.toolsByName = tools.stream().collect(Collectors.toMap(ToolDefinition::getName, Function.identity()));
        this.lifecycleHooks = lifecycleHooks;
        this.memoryManager = memoryManager;
        this.contextPolicyPort = contextPolicyPort == null ? new AllowAllContextToolPolicyPort() : contextPolicyPort;
    }

    public AgentHarness(LlmProvider llmProvider, List<ToolDefinition> tools, List<HarnessLifecycleHooks> lifecycleHooks, MemoryManager memoryManager) {
        this(llmProvider, tools, lifecycleHooks, memoryManager, new AllowAllContextToolPolicyPort());
    }

    /**
     * Executes a task using dynamic sequencing.
     * The model interprets instructions and determines the sequence of actions.
     */
    public String executeTask(String sessionId, AgentConfiguration config, String taskDescription) {
        // 1. Cross-Session Memory Management
        String previousContext = memoryManager.loadContext(sessionId);
        String currentContext = previousContext.isEmpty() ? taskDescription : previousContext + "\nNew Task: " + taskDescription;
        
        // 2. Configuration-Driven Tool Scoping
        List<ToolDefinition> enabledTools = allTools.stream()
                .filter(t -> config.getEnabledTools().contains(t.getName()))
                .collect(Collectors.toList());

        int maxIterations = 10;
        int currentIteration = 0;
        String systemPrompt = buildContextAwareSystemPrompt(config);
        
        while (currentIteration < maxIterations) {
            LlmProvider.ModelResponse response = llmProvider.invoke(systemPrompt, currentContext, enabledTools);
            
            if (!response.isToolCall) {
                // The model decided the task is complete and returned text
                memoryManager.saveContext(sessionId, currentContext + "\nResult: " + response.textContent);
                return response.textContent;
            }
            
            ToolDefinition tool = toolsByName.get(response.toolName);
            if (tool == null || !config.getEnabledTools().contains(tool.getName())) {
                currentContext += "\nSystem Error: Tool " + response.toolName + " not found or not enabled.";
                currentIteration++;
                continue;
            }

            ContextToolPolicyResult policyCheckResult = evaluateContextPolicy(sessionId, config, tool, response.toolArguments);
            AgentHarnessExecutionContext executionContext = AgentHarnessExecutionContext.from(sessionId, config);
            
            // Lifecycle Hook: Before Tool Call
            for (HarnessLifecycleHooks hook : lifecycleHooks) {
                hook.beforeToolCall(executionContext, tool, response.toolArguments);
            }

            if (policyCheckResult != null && !policyCheckResult.permitsUse()) {
                String blockedMessage = "Task blocked by context policy for profile "
                        + config.getContextProfileId() + ": " + policyCheckResult.getReason();
                memoryManager.saveContext(sessionId, currentContext + "\n" + blockedMessage);
                return blockedMessage;
            }
            
            // Execute Tool Callback
            String toolResult;
            try {
                toolResult = tool.execute(response.toolArguments);
            } catch (Exception e) {
                toolResult = "Error executing tool: " + e.getMessage();
            }
            
            // Lifecycle Hook: After Tool Call
            for (HarnessLifecycleHooks hook : lifecycleHooks) {
                hook.afterToolCall(executionContext, tool, toolResult);
            }
            
            // Append result to context for next dynamic sequence step
            if (policyCheckResult != null) {
                currentContext += "\nContext policy " + policyCheckResult.getDecision()
                        + " for profile " + config.getContextProfileId()
                        + evidenceSummary(config.getEvidencePackReferences()) + ".";
            }
            currentContext += "\nTool " + tool.getName() + " returned: " + toolResult;
            currentIteration++;
        }
        
        memoryManager.saveContext(sessionId, currentContext + "\nTask terminated after max iterations.");
        return "Task terminated after reaching maximum iterations (10).";
    }

    private String buildContextAwareSystemPrompt(AgentConfiguration config) {
        String systemPrompt = config.getSystemPrompt();
        if (!config.hasContextProfile()) {
            return systemPrompt;
        }

        return systemPrompt + "\n\nEnterprise Context Architecture controls:\n"
                + "- Context profile id: " + config.getContextProfileId() + "\n"
                + "- Use context only when ECA policy allows it and cite available evidence pack references.";
    }

    private ContextToolPolicyResult evaluateContextPolicy(String sessionId, AgentConfiguration config, ToolDefinition tool, com.fasterxml.jackson.databind.JsonNode input) {
        if (!config.hasContextProfile()) {
            return null;
        }

        ContextToolPolicyResult result;
        try {
            result = contextPolicyPort.checkToolCall(new ContextToolPolicyRequest(
                    sessionId,
                    config.getAgentId(),
                    config.getContextProfileId(),
                    tool.getName(),
                    input,
                    config.getPermissions()));
        } catch (Exception e) {
            result = ContextToolPolicyResult.denied(
                    config.getContextProfileId(),
                    "Context policy check failed: " + e.getMessage(),
                    config.getEvidencePackReferences());
        }

        if (result == null) {
            result = ContextToolPolicyResult.denied(
                    config.getContextProfileId(),
                    "Context policy port returned no decision.",
                    config.getEvidencePackReferences());
        }

        config.setPolicyCheckResult(result);
        config.setEvidencePackReferences(mergeEvidencePackReferences(
                config.getEvidencePackReferences(),
                result.getEvidencePackReferences()));
        return result;
    }

    private List<String> mergeEvidencePackReferences(List<String> existingReferences, List<String> newReferences) {
        List<String> merged = new ArrayList<>();
        addReferences(merged, existingReferences);
        addReferences(merged, newReferences);
        return merged;
    }

    private void addReferences(List<String> target, List<String> references) {
        if (references == null) {
            return;
        }
        for (String reference : references) {
            if (reference != null && !reference.isBlank() && !target.contains(reference)) {
                target.add(reference);
            }
        }
    }

    private String evidenceSummary(List<String> evidencePackReferences) {
        if (evidencePackReferences == null || evidencePackReferences.isEmpty()) {
            return "";
        }
        return " with evidence packs " + String.join(",", evidencePackReferences);
    }
}
