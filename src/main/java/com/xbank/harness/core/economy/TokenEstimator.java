package com.xbank.harness.core.economy;

import com.xbank.harness.core.harness.LlmModelProfile;
import com.xbank.harness.core.harness.ToolDefinition;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TokenEstimator {
    private static final double CHARS_PER_TOKEN = 4.0;

    public int estimateTextTokens(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(value.length() / CHARS_PER_TOKEN));
    }

    public int estimateToolTokens(List<ToolDefinition> tools) {
        if (tools == null || tools.isEmpty()) {
            return 0;
        }
        return tools.stream()
                .mapToInt(tool -> estimateTextTokens(tool.getName())
                        + estimateTextTokens(tool.getDescription())
                        + estimateTextTokens(tool.getInputSchema()))
                .sum();
    }

    public int estimateInputTokens(String systemPrompt, String userPrompt, List<ToolDefinition> tools) {
        return estimateTextTokens(systemPrompt)
                + estimateTextTokens(userPrompt)
                + estimateToolTokens(tools);
    }

    public double estimateCostUsd(LlmModelProfile profile, int totalTokens) {
        if (profile == null || totalTokens <= 0 || profile.getCostPer1kTokensUsd() <= 0) {
            return 0.0;
        }
        return (totalTokens / 1000.0) * profile.getCostPer1kTokensUsd();
    }
}
