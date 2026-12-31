package com.xbank.harness.compliance.domain;

import java.util.Arrays;

/**
 * Immutable 1536-dimensional embedding vector value object aligned with PostgreSQL {@code vector(1536)}.
 */
public final class EmbeddingVector {

    public static final int EXPECTED_DIMENSIONS = 1536;

    private final float[] values;

    public EmbeddingVector(float[] values) {
        if (values == null || values.length != EXPECTED_DIMENSIONS) {
            int actual = values == null ? 0 : values.length;
            throw new IllegalArgumentException(
                    "EmbeddingVector must have exactly " + EXPECTED_DIMENSIONS + " dimensions (got " + actual + ").");
        }
        float[] copy = new float[EXPECTED_DIMENSIONS];
        for (int i = 0; i < EXPECTED_DIMENSIONS; i++) {
            float v = values[i];
            if (!Float.isFinite(v)) {
                throw new IllegalArgumentException("EmbeddingVector contains non-finite value at index " + i);
            }
            copy[i] = v;
        }
        this.values = copy;
    }

    public int dimensions() {
        return values.length;
    }

    public float[] toFloatArray() {
        return Arrays.copyOf(values, values.length);
    }

    public String toPgVectorLiteral() {
        StringBuilder sb = new StringBuilder(values.length * 10);
        sb.append('[');
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(values[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    public static EmbeddingVector parsePgVectorLiteral(String literal) {
        if (literal == null || literal.isBlank()) {
            throw new IllegalArgumentException("pgvector literal must not be blank.");
        }
        String trimmed = literal.trim();
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            throw new IllegalArgumentException("pgvector literal must be enclosed in brackets '[...]'.");
        }
        String body = trimmed.substring(1, trimmed.length() - 1).trim();
        String[] parts = body.isEmpty() ? new String[0] : body.split(",");
        float[] parsed = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            parsed[i] = Float.parseFloat(parts[i].trim());
        }
        return new EmbeddingVector(parsed);
    }

    public double cosineSimilarity(EmbeddingVector other) {
        if (other == null) {
            throw new IllegalArgumentException("other vector must not be null.");
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < values.length; i++) {
            dot += values[i] * other.values[i];
            normA += values[i] * values[i];
            normB += other.values[i] * other.values[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0.0 ? 0.0 : dot / denom;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof EmbeddingVector other)) {
            return false;
        }
        return Arrays.equals(this.values, other.values);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }
}
