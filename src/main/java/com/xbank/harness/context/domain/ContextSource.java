package com.xbank.harness.context.domain;

import java.time.Instant;
import java.util.Objects;

public record ContextSource(
        String sourceSystem,
        String sourceUri,
        String owner,
        Instant retrievedAt
) {

    public ContextSource {
        sourceSystem = requireNonBlank(sourceSystem, "Source system cannot be blank.");
        sourceUri = requireNonBlank(sourceUri, "Source URI cannot be blank.");
        owner = requireNonBlank(owner, "Source owner cannot be blank.");
        retrievedAt = Objects.requireNonNull(retrievedAt, "Retrieved timestamp cannot be null.");
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
