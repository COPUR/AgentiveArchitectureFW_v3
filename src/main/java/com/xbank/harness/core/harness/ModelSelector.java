package com.xbank.harness.core.harness;

import com.xbank.harness.core.config.AgentConfiguration;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ModelSelector {

    private final ModelCatalog modelCatalog;

    public ModelSelector(ModelCatalog modelCatalog) {
        this.modelCatalog = modelCatalog;
    }

    public static ModelSelector withProfiles(List<LlmModelProfile> profiles) {
        ModelCatalogProperties properties = new ModelCatalogProperties();
        properties.setProfiles(profiles);
        return new ModelSelector(new ModelCatalog(properties, "", "", "configured-model"));
    }

    public ModelSelectionDecision select(AgentConfiguration config, String taskDescription, List<ToolDefinition> tools) {
        return select(config, taskDescription, tools, 0);
    }

    public ModelSelectionDecision select(
            AgentConfiguration config,
            String taskDescription,
            List<ToolDefinition> tools,
            int estimatedTokens) {
        List<LlmModelProfile> candidates = modelCatalog.availableProfiles();
        if (candidates.isEmpty()) {
            return ModelSelectionDecision.noMatch("No enabled model profiles are configured.");
        }

        if (config != null && config.hasPinnedModelProfile()) {
            return candidates.stream()
                    .filter(profile -> config.getPinnedModelProfileId().equals(profile.getProfileId()))
                    .findFirst()
                    .map(profile -> ModelSelectionDecision.selected(
                            profile,
                            "Pinned model profile selected by explicit agent override."
                                    + costReason(profile, estimatedTokens),
                            1.0,
                            estimatedTokens,
                            estimateCost(profile, estimatedTokens)))
                    .orElseGet(() -> ModelSelectionDecision.noMatch(
                            "Pinned model profile " + config.getPinnedModelProfileId() + " is not enabled or configured."));
        }

        List<LlmModelProfile> filtered = applyConstraints(candidates, config);
        if (filtered.isEmpty()) {
            return ModelSelectionDecision.noMatch("No model profile satisfies the agent model constraints.");
        }

        ScoreContext scoreContext = ScoreContext.from(filtered);
        return filtered.stream()
                .map(profile -> new ScoredProfile(profile, score(profile, config, scoreContext)))
                .max(Comparator.comparingDouble(ScoredProfile::score))
                .map(scored -> ModelSelectionDecision.selected(
                        scored.profile(),
                        reason(scored.profile(), scored.score(), config, estimatedTokens),
                        scored.score(),
                        estimatedTokens,
                        estimateCost(scored.profile(), estimatedTokens)))
                .orElseGet(() -> ModelSelectionDecision.noMatch("Unable to score configured model profiles."));
    }

    private List<LlmModelProfile> applyConstraints(List<LlmModelProfile> candidates, AgentConfiguration config) {
        if (config == null) {
            return candidates;
        }

        Set<String> allowed = config.getAllowedModelProfileIds().stream()
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.toSet());

        Set<String> requiredCapabilities = config.getRequiredModelCapabilities().stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        return candidates.stream()
                .filter(profile -> allowed.isEmpty() || allowed.contains(profile.getProfileId()))
                .filter(profile -> hasCapabilities(profile, requiredCapabilities))
                .toList();
    }

    private boolean hasCapabilities(LlmModelProfile profile, Set<String> requiredCapabilities) {
        if (requiredCapabilities.isEmpty()) {
            return true;
        }
        Set<String> profileCapabilities = profile.getCapabilities().stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        return profileCapabilities.containsAll(requiredCapabilities);
    }

    private double score(LlmModelProfile profile, AgentConfiguration config, ScoreContext scoreContext) {
        double qualityWeight = normalizedWeight(config == null ? 0.35 : config.getQualityWeight());
        double benchmarkWeight = normalizedWeight(config == null ? 0.25 : config.getBenchmarkWeight());
        double economyWeight = normalizedWeight(config == null ? 0.20 : config.getEconomyWeight());
        double latencyWeight = normalizedWeight(config == null ? 0.10 : config.getLatencyWeight());
        double contextWeight = normalizedWeight(config == null ? 0.10 : config.getContextWindowWeight());
        double totalWeight = qualityWeight + benchmarkWeight + economyWeight + latencyWeight + contextWeight;
        if (totalWeight <= 0) {
            totalWeight = 1.0;
        }

        double quality = clamp(profile.getQualityScore());
        double benchmark = clamp(profile.getBenchmarkScore());
        double economy = scoreContext.maxCost() <= 0
                ? 1.0
                : 1.0 - clamp(profile.getCostPer1kTokensUsd() / scoreContext.maxCost());
        double latency = scoreContext.maxLatency() <= 0
                ? 1.0
                : 1.0 - clamp((double) profile.getAverageLatencyMs() / scoreContext.maxLatency());
        double context = scoreContext.maxContextWindow() <= 0
                ? 0.0
                : clamp((double) profile.getContextWindowTokens() / scoreContext.maxContextWindow());

        return ((quality * qualityWeight)
                + (benchmark * benchmarkWeight)
                + (economy * economyWeight)
                + (latency * latencyWeight)
                + (context * contextWeight)) / totalWeight;
    }

    private String reason(LlmModelProfile profile, double score, AgentConfiguration config, int estimatedTokens) {
        return "Automated model route selected profile " + profile.getProfileId()
                + " (" + profile.getProvider() + "/" + profile.getModelName() + ")"
                + " with score " + String.format(Locale.ROOT, "%.3f", score)
                + " using capabilities " + profile.getCapabilities()
                + " and weights q=" + weight(config == null ? 0.35 : config.getQualityWeight())
                + ", benchmark=" + weight(config == null ? 0.25 : config.getBenchmarkWeight())
                + ", economy=" + weight(config == null ? 0.20 : config.getEconomyWeight())
                + ", latency=" + weight(config == null ? 0.10 : config.getLatencyWeight())
                + ", context=" + weight(config == null ? 0.10 : config.getContextWindowWeight()) + "."
                + costReason(profile, estimatedTokens);
    }

    private String costReason(LlmModelProfile profile, int estimatedTokens) {
        if (estimatedTokens <= 0 || profile == null) {
            return "";
        }
        return " Estimated demand "
                + estimatedTokens
                + " tokens, estimated cost USD "
                + String.format(Locale.ROOT, "%.6f", estimateCost(profile, estimatedTokens))
                + ".";
    }

    private double estimateCost(LlmModelProfile profile, int estimatedTokens) {
        if (profile == null || estimatedTokens <= 0 || profile.getCostPer1kTokensUsd() <= 0) {
            return 0.0;
        }
        return (estimatedTokens / 1000.0) * profile.getCostPer1kTokensUsd();
    }

    private double normalizedWeight(double weight) {
        return Math.max(0.0, weight);
    }

    private String weight(double weight) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0.0, weight));
    }

    private double clamp(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }

    private record ScoredProfile(LlmModelProfile profile, double score) {
    }

    private record ScoreContext(double maxCost, double maxLatency, double maxContextWindow) {
        static ScoreContext from(List<LlmModelProfile> profiles) {
            double maxCost = profiles.stream()
                    .mapToDouble(LlmModelProfile::getCostPer1kTokensUsd)
                    .max()
                    .orElse(0.0);
            double maxLatency = profiles.stream()
                    .mapToDouble(LlmModelProfile::getAverageLatencyMs)
                    .max()
                    .orElse(0.0);
            double maxContextWindow = profiles.stream()
                    .mapToDouble(LlmModelProfile::getContextWindowTokens)
                    .max()
                    .orElse(0.0);
            return new ScoreContext(maxCost, maxLatency, maxContextWindow);
        }
    }
}
