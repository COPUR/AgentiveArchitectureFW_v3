package com.xbank.harness.core.harness;

import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.core.economy.AiEconomyLedger;
import com.xbank.harness.core.economy.AiEconomyRecord;
import com.xbank.harness.core.economy.PromptContextCompiler;
import com.xbank.harness.core.economy.TokenEstimator;
import com.xbank.harness.core.memory.MemoryManager;
import com.xbank.harness.context.application.port.out.ContextToolPolicyPort;
import com.xbank.harness.context.application.port.out.ContextToolPolicyRequest;
import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;
import com.xbank.harness.context.application.service.AllowAllContextToolPolicyPort;
import com.xbank.harness.observability.EpochTimestamp;
import com.xbank.harness.observability.W3cTraceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
    private final ModelSelector modelSelector;
    private final TokenEstimator tokenEstimator;
    private final PromptContextCompiler promptContextCompiler;
    private final AiEconomyLedger economyLedger;

    @Autowired
    public AgentHarness(LlmProvider llmProvider, List<ToolDefinition> tools, List<HarnessLifecycleHooks> lifecycleHooks,
                        MemoryManager memoryManager, ContextToolPolicyPort contextPolicyPort, ModelSelector modelSelector,
                        TokenEstimator tokenEstimator, PromptContextCompiler promptContextCompiler,
                        AiEconomyLedger economyLedger) {
        this.llmProvider = llmProvider;
        this.allTools = tools;
        this.toolsByName = tools.stream().collect(Collectors.toMap(ToolDefinition::getName, Function.identity()));
        this.lifecycleHooks = lifecycleHooks;
        this.memoryManager = memoryManager;
        this.contextPolicyPort = contextPolicyPort == null ? new AllowAllContextToolPolicyPort() : contextPolicyPort;
        this.modelSelector = modelSelector == null
                ? ModelSelector.withProfiles(List.of(LlmModelProfile.legacyDefault("", "", "test-model")))
                : modelSelector;
        this.tokenEstimator = tokenEstimator == null ? new TokenEstimator() : tokenEstimator;
        this.promptContextCompiler = promptContextCompiler == null
                ? new PromptContextCompiler(this.tokenEstimator)
                : promptContextCompiler;
        this.economyLedger = economyLedger == null ? new AiEconomyLedger() : economyLedger;
    }

    public AgentHarness(LlmProvider llmProvider, List<ToolDefinition> tools, List<HarnessLifecycleHooks> lifecycleHooks,
                        MemoryManager memoryManager, ContextToolPolicyPort contextPolicyPort, ModelSelector modelSelector) {
        this(llmProvider, tools, lifecycleHooks, memoryManager, contextPolicyPort, modelSelector,
                new TokenEstimator(), null, new AiEconomyLedger());
    }

    public AgentHarness(LlmProvider llmProvider, List<ToolDefinition> tools, List<HarnessLifecycleHooks> lifecycleHooks,
                        MemoryManager memoryManager, ContextToolPolicyPort contextPolicyPort) {
        this(llmProvider, tools, lifecycleHooks, memoryManager, contextPolicyPort,
                ModelSelector.withProfiles(List.of(LlmModelProfile.legacyDefault("", "", "test-model"))));
    }

    public AgentHarness(LlmProvider llmProvider, List<ToolDefinition> tools, List<HarnessLifecycleHooks> lifecycleHooks, MemoryManager memoryManager) {
        this(llmProvider, tools, lifecycleHooks, memoryManager, new AllowAllContextToolPolicyPort());
    }

    /**
     * Executes a task using dynamic sequencing.
     * The model interprets instructions and determines the sequence of actions.
     */
    public String executeTask(String sessionId, AgentConfiguration config, String taskDescription) {
        W3cTraceContext currentTraceContext = W3cTraceContext.fromOrCreate(config.getTraceparent(), config.getTracestate());
        config.setTraceparent(currentTraceContext.traceparent());
        config.setTracestate(currentTraceContext.tracestate());
        if (config.getStartedEpochMillis() <= 0) {
            config.setStartedEpochMillis(EpochTimestamp.now().epochMillis());
        }

        // 1. Cross-Session Memory Management
        String previousContext = memoryManager.loadContext(sessionId);
        String currentContext = promptContextCompiler.compile(previousContext, taskDescription, config);
        
        // 2. Configuration-Driven Tool Scoping
        List<ToolDefinition> enabledTools = allTools.stream()
                .filter(t -> config.getEnabledTools().contains(t.getName()))
                .collect(Collectors.toList());

        String systemPrompt = buildContextAwareSystemPrompt(config);
        int estimatedInputTokens = tokenEstimator.estimateInputTokens(systemPrompt, currentContext, enabledTools);
        int plannedOutputTokens = outputBudget(config);
        ModelSelectionDecision modelDecision = modelSelector.select(
                config,
                taskDescription,
                enabledTools,
                estimatedInputTokens + plannedOutputTokens);
        if (!modelDecision.hasSelection()) {
            String blockedMessage = "Task blocked: no eligible model profile. " + modelDecision.getReason();
            memoryManager.saveContext(sessionId, currentContext + "\n" + blockedMessage);
            return blockedMessage;
        }
        config.setSelectedModelProfileId(modelDecision.getSelectedProfile().getProfileId());
        config.setSelectedModelReason(modelDecision.getReason());
        currentContext += "\nModel route: " + modelDecision.getReason();

        int maxIterations = 10;
        int currentIteration = 0;
        
        while (currentIteration < maxIterations) {
            int inputTokens = tokenEstimator.estimateInputTokens(systemPrompt, currentContext, enabledTools);
            int outputBudgetTokens = outputBudget(config);
            String budgetBlock = budgetBlockMessage(config, modelDecision.getSelectedProfile(), inputTokens, outputBudgetTokens);
            if (budgetBlock != null) {
                W3cTraceContext blockedTraceContext = currentTraceContext.nextSpan();
                config.setTraceparent(blockedTraceContext.traceparent());
                recordEconomy(
                        sessionId,
                        config,
                        "MODEL_BUDGET_BLOCK",
                        modelDecision.getSelectedProfile(),
                        inputTokens,
                        outputBudgetTokens,
                        budgetBlock,
                        blockedTraceContext);
                memoryManager.saveContext(sessionId, currentContext + "\n" + budgetBlock);
                return budgetBlock;
            }

            W3cTraceContext modelTraceContext = currentTraceContext.nextSpan();
            config.setTraceparent(modelTraceContext.traceparent());
            config.setTracestate(modelTraceContext.tracestate());
            LlmProvider.ModelResponse response = llmProvider.invoke(
                    systemPrompt,
                    currentContext,
                    enabledTools,
                    modelDecision.getSelectedProfile(),
                    modelTraceContext);
            int outputTokens = estimateResponseTokens(response);
            recordEconomy(
                    sessionId,
                    config,
                    "MODEL_CALL",
                    modelDecision.getSelectedProfile(),
                    inputTokens,
                    outputTokens,
                    "iteration=" + (currentIteration + 1),
                    modelTraceContext);
            currentTraceContext = modelTraceContext;
            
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

    private int outputBudget(AgentConfiguration config) {
        if (config == null || config.getMaxOutputTokens() <= 0) {
            return 4096;
        }
        return config.getMaxOutputTokens();
    }

    private String budgetBlockMessage(AgentConfiguration config, LlmModelProfile profile, int inputTokens, int outputBudgetTokens) {
        int plannedTotalTokens = inputTokens + outputBudgetTokens;
        if (config != null && config.getMaxInputTokens() > 0 && inputTokens > config.getMaxInputTokens()) {
            return "Task blocked: estimated AI input tokens " + inputTokens
                    + " exceed maxInputTokens " + config.getMaxInputTokens() + ".";
        }
        if (config != null && config.getMaxTotalTokens() > 0 && plannedTotalTokens > config.getMaxTotalTokens()) {
            return "Task blocked: estimated AI total tokens " + plannedTotalTokens
                    + " exceed maxTotalTokens " + config.getMaxTotalTokens() + ".";
        }
        if (profile != null && profile.getContextWindowTokens() > 0 && plannedTotalTokens > profile.getContextWindowTokens()) {
            return "Task blocked: estimated AI total tokens " + plannedTotalTokens
                    + " exceed selected model context window " + profile.getContextWindowTokens() + ".";
        }
        double estimatedCost = tokenEstimator.estimateCostUsd(profile, plannedTotalTokens);
        if (config != null && config.getMaxEstimatedCostUsd() > 0 && estimatedCost > config.getMaxEstimatedCostUsd()) {
            return "Task blocked: estimated AI cost USD " + formatMoney(estimatedCost)
                    + " exceeds maxEstimatedCostUsd " + formatMoney(config.getMaxEstimatedCostUsd()) + ".";
        }
        return null;
    }

    private int estimateResponseTokens(LlmProvider.ModelResponse response) {
        if (response == null) {
            return 0;
        }
        if (response.isToolCall) {
            String arguments = response.toolArguments == null ? "" : response.toolArguments.toString();
            return tokenEstimator.estimateTextTokens(response.toolName) + tokenEstimator.estimateTextTokens(arguments);
        }
        return tokenEstimator.estimateTextTokens(response.textContent);
    }

    private void recordEconomy(
            String sessionId,
            AgentConfiguration config,
            String operation,
            LlmModelProfile profile,
            int inputTokens,
            int outputTokens,
            String notes) {
        recordEconomy(sessionId, config, operation, profile, inputTokens, outputTokens, notes, null);
    }

    private void recordEconomy(
            String sessionId,
            AgentConfiguration config,
            String operation,
            LlmModelProfile profile,
            int inputTokens,
            int outputTokens,
            String notes,
            W3cTraceContext traceContext) {
        economyLedger.record(new AiEconomyRecord(
                sessionId,
                config == null ? null : config.getAgentId(),
                config == null ? null : config.getWorkItemReference(),
                operation,
                profile == null ? null : profile.getProfileId(),
                profile == null ? null : profile.getModelName(),
                inputTokens,
                outputTokens,
                tokenEstimator.estimateCostUsd(profile, inputTokens + outputTokens),
                notes,
                traceContext));
    }

    private String formatMoney(double value) {
        return String.format(Locale.ROOT, "%.6f", value);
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
