package com.xbank.harness.governance.domain;

/**
 * Deterministic outcome of validating, rendering, and publishing a {@link LocalEnvInventorySnapshot}.
 */
public record LocalEnvInventoryPublication(
        boolean accepted,
        boolean idempotent,
        String code,
        String message,
        String sha256Hex,
        String renderedMarkdown
) {

    public static LocalEnvInventoryPublication published(String sha256Hex, String renderedMarkdown) {
        return new LocalEnvInventoryPublication(
                true,
                false,
                "PUBLISHED",
                "Local environment inventory validated and persisted without secrets.",
                sha256Hex,
                renderedMarkdown
        );
    }

    public static LocalEnvInventoryPublication idempotentNoOp(String sha256Hex, String renderedMarkdown) {
        return new LocalEnvInventoryPublication(
                true,
                true,
                "PUBLISHED",
                "Equivalent local environment inventory already published; no duplicate write performed.",
                sha256Hex,
                renderedMarkdown
        );
    }

    public static LocalEnvInventoryPublication rejected(String code, String message) {
        return new LocalEnvInventoryPublication(false, false, code, message, null, null);
    }
}
