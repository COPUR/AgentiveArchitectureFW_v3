package com.xbank.harness.context.domain;

public record TrustScore(double value, String rationale) {

    public TrustScore {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0d || value > 1.0d) {
            throw new IllegalArgumentException("Trust score value must be between 0.0 and 1.0.");
        }
        rationale = requireNonBlank(rationale, "Trust score rationale cannot be blank.");
    }

    public boolean meets(TrustScore threshold) {
        if (threshold == null) {
            throw new IllegalArgumentException("Trust score threshold cannot be null.");
        }
        return value >= threshold.value;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
