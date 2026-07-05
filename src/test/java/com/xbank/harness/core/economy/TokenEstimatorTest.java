package com.xbank.harness.core.economy;

import com.xbank.harness.core.harness.LlmModelProfile;
import com.xbank.harness.core.harness.ToolDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenEstimatorTest {

    @Test
    void estimatesInputTokensFromPromptAndToolSchema() {
        TokenEstimator estimator = new TokenEstimator();
        ToolDefinition tool = new ToolDefinition() {
            @Override
            public String getName() { return "classify_jira_work_item"; }

            @Override
            public String getDescription() { return "Classifies Jira issue type and commitments."; }

            @Override
            public String getInputSchema() { return "{\"type\":\"object\"}"; }

            @Override
            public String execute(com.fasterxml.jackson.databind.JsonNode input) { return "{}"; }
        };

        int tokens = estimator.estimateInputTokens("system", "task description", List.of(tool));

        assertTrue(tokens > estimator.estimateTextTokens("system"));
        assertTrue(tokens > estimator.estimateTextTokens("task description"));
    }

    @Test
    void estimatesCostFromModelProfileRate() {
        TokenEstimator estimator = new TokenEstimator();
        LlmModelProfile profile = new LlmModelProfile();
        profile.setCostPer1kTokensUsd(0.02);

        assertEquals(0.05, estimator.estimateCostUsd(profile, 2500), 0.000001);
    }
}
