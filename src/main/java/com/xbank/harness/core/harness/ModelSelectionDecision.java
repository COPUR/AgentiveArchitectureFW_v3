package com.xbank.harness.core.harness;

public class ModelSelectionDecision {

    private final LlmModelProfile selectedProfile;
    private final String reason;
    private final double score;
    private final int estimatedTokens;
    private final double estimatedCostUsd;

    private ModelSelectionDecision(
            LlmModelProfile selectedProfile,
            String reason,
            double score,
            int estimatedTokens,
            double estimatedCostUsd) {
        this.selectedProfile = selectedProfile;
        this.reason = reason;
        this.score = score;
        this.estimatedTokens = Math.max(0, estimatedTokens);
        this.estimatedCostUsd = Math.max(0.0, estimatedCostUsd);
    }

    public static ModelSelectionDecision selected(LlmModelProfile selectedProfile, String reason, double score) {
        return selected(selectedProfile, reason, score, 0, 0.0);
    }

    public static ModelSelectionDecision selected(
            LlmModelProfile selectedProfile,
            String reason,
            double score,
            int estimatedTokens,
            double estimatedCostUsd) {
        return new ModelSelectionDecision(selectedProfile, reason, score, estimatedTokens, estimatedCostUsd);
    }

    public static ModelSelectionDecision noMatch(String reason) {
        return new ModelSelectionDecision(null, reason, 0.0, 0, 0.0);
    }

    public boolean hasSelection() {
        return selectedProfile != null;
    }

    public LlmModelProfile getSelectedProfile() {
        return selectedProfile;
    }

    public String getReason() {
        return reason;
    }

    public double getScore() {
        return score;
    }

    public int getEstimatedTokens() {
        return estimatedTokens;
    }

    public double getEstimatedCostUsd() {
        return estimatedCostUsd;
    }
}
