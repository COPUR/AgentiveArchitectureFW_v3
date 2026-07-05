package com.xbank.harness.core.economy;

import com.xbank.harness.core.config.AgentConfiguration;
import org.springframework.stereotype.Component;

@Component
public class PromptContextCompiler {
    private static final int DEFAULT_MAX_INPUT_TOKENS = 24000;

    private final TokenEstimator tokenEstimator;

    public PromptContextCompiler(TokenEstimator tokenEstimator) {
        this.tokenEstimator = tokenEstimator;
    }

    public String compile(String previousContext, String taskDescription, AgentConfiguration config) {
        String task = safe(taskDescription);
        if (config != null && !config.isPromptOptimizationEnabled()) {
            return safe(previousContext).isBlank() ? task : safe(previousContext) + "\nNew Task: " + task;
        }

        String memory = safe(previousContext);
        if (memory.isBlank()) {
            return task;
        }

        int maxInputTokens = config == null || config.getMaxInputTokens() <= 0
                ? DEFAULT_MAX_INPUT_TOKENS
                : config.getMaxInputTokens();
        int memoryTokenBudget = Math.max(512, maxInputTokens / 3);
        String compactedMemory = trimToTokenBudget(memory, memoryTokenBudget);
        if (compactedMemory.isBlank()) {
            return task;
        }

        return "Relevant prior context (deterministically compacted):\n"
                + compactedMemory
                + "\nNew Task: "
                + task;
    }

    public String trimToTokenBudget(String value, int tokenBudget) {
        String safeValue = safe(value);
        if (tokenBudget <= 0 || safeValue.isBlank()) {
            return "";
        }
        if (tokenEstimator.estimateTextTokens(safeValue) <= tokenBudget) {
            return safeValue;
        }
        int charBudget = Math.max(1, tokenBudget * 4);
        int start = Math.max(0, safeValue.length() - charBudget);
        String trimmed = safeValue.substring(start).stripLeading();
        return "[older context omitted by budget]\n" + trimmed;
    }

    private String safe(String value) {
        return value == null ? "" : value.strip();
    }
}
