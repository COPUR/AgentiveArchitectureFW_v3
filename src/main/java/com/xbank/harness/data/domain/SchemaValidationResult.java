package com.xbank.harness.data.domain;

import java.util.List;

/**
 * Result of validating typed domain artifacts against governed schema rules.
 */
public record SchemaValidationResult(
        boolean valid,
        List<String> errors
) {
    public SchemaValidationResult {
        errors = errors == null ? List.of() : List.copyOf(errors);
    }

    public static SchemaValidationResult ok() {
        return new SchemaValidationResult(true, List.of());
    }

    public static SchemaValidationResult ofErrors(List<String> errors) {
        return errors == null || errors.isEmpty()
                ? ok()
                : new SchemaValidationResult(false, List.copyOf(errors));
    }
}
