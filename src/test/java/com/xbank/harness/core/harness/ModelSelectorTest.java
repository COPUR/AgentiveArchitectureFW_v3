package com.xbank.harness.core.harness;

import com.xbank.harness.core.config.AgentConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelSelectorTest {

    @Test
    void selectsStrongModelWhenQualityAndBenchmarkMatterMost() {
        ModelSelector selector = ModelSelector.withProfiles(List.of(
                profile("economy-slm", 0.55, 0.50, 0.01, 500, 8192),
                profile("frontier-reasoner", 0.96, 0.94, 0.40, 1800, 128000)));
        AgentConfiguration config = baseConfig();
        config.setQualityWeight(0.45);
        config.setBenchmarkWeight(0.40);
        config.setEconomyWeight(0.05);
        config.setLatencyWeight(0.05);
        config.setContextWindowWeight(0.05);

        ModelSelectionDecision decision = selector.select(config, "Design regulated architecture", List.of());

        assertTrue(decision.hasSelection());
        assertEquals("frontier-reasoner", decision.getSelectedProfile().getProfileId());
        assertTrue(decision.getReason().contains("Automated model route"));
    }

    @Test
    void selectsEconomyModelWhenCostMattersMost() {
        ModelSelector selector = ModelSelector.withProfiles(List.of(
                profile("economy-slm", 0.70, 0.65, 0.01, 500, 8192),
                profile("frontier-reasoner", 0.96, 0.94, 0.40, 1800, 128000)));
        AgentConfiguration config = baseConfig();
        config.setQualityWeight(0.05);
        config.setBenchmarkWeight(0.05);
        config.setEconomyWeight(0.80);
        config.setLatencyWeight(0.05);
        config.setContextWindowWeight(0.05);

        ModelSelectionDecision decision = selector.select(config, "Summarize known context", List.of());

        assertTrue(decision.hasSelection());
        assertEquals("economy-slm", decision.getSelectedProfile().getProfileId());
    }

    @Test
    void includesEstimatedCostWhenTokenDemandIsProvided() {
        ModelSelector selector = ModelSelector.withProfiles(List.of(
                profile("economy-slm", 0.70, 0.65, 0.02, 500, 8192)));
        AgentConfiguration config = baseConfig();

        ModelSelectionDecision decision = selector.select(config, "Summarize known context", List.of(), 2500);

        assertTrue(decision.hasSelection());
        assertEquals(2500, decision.getEstimatedTokens());
        assertEquals(0.05, decision.getEstimatedCostUsd(), 0.000001);
        assertTrue(decision.getReason().contains("Estimated demand 2500 tokens"));
    }

    @Test
    void returnsNoMatchWhenCapabilitiesCannotBeSatisfied() {
        ModelSelector selector = ModelSelector.withProfiles(List.of(
                profile("text-only", 0.70, 0.65, 0.01, 500, 8192)));
        AgentConfiguration config = baseConfig();
        config.setRequiredModelCapabilities(List.of("vision"));

        ModelSelectionDecision decision = selector.select(config, "Inspect diagram", List.of());

        assertFalse(decision.hasSelection());
        assertTrue(decision.getReason().contains("No model profile satisfies"));
    }

    private AgentConfiguration baseConfig() {
        AgentConfiguration config = new AgentConfiguration();
        config.setAgentId("agent-test");
        config.setRequiredModelCapabilities(List.of("regulated-architecture", "tool-calling"));
        return config;
    }

    private LlmModelProfile profile(String id, double quality, double benchmark, double cost, long latency, int contextWindow) {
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
}
