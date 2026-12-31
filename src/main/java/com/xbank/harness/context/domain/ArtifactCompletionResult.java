package com.xbank.harness.context.domain;

public record ArtifactCompletionResult(
        boolean completed,
        String code,
        String artifactId,
        MaterialArtifactType artifactType,
        String detail
) {
    public ArtifactCompletionResult {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Completion result code cannot be blank.");
        }
        if (artifactId == null || artifactId.isBlank()) {
            throw new IllegalArgumentException("Artifact id cannot be blank.");
        }
        if (artifactType == null) {
            throw new IllegalArgumentException("Artifact type cannot be null.");
        }
        detail = detail == null ? "" : detail;
    }
}
