package com.xbank.harness.governance.domain;

import java.util.List;

/**
 * Deterministic policy evaluation verdict for a {@code [DOCKER-REQ]} request.
 */
public record DockerRequestDecision(
        DockerRequestVerdict verdict,
        String code,
        String message,
        List<String> parsedCommands
) {

    public DockerRequestDecision {
        parsedCommands = parsedCommands == null ? List.of() : List.copyOf(parsedCommands);
    }

    public static DockerRequestDecision directAllowed(List<String> commands) {
        return new DockerRequestDecision(
                DockerRequestVerdict.DIRECT_ALLOWED,
                "DIRECT_ALLOWED",
                "All commands comply with direct read/bounded execution guardrails.",
                commands
        );
    }

    public static DockerRequestDecision approvalRequired(List<String> commands, String message) {
        return new DockerRequestDecision(
                DockerRequestVerdict.OWNER_APPROVAL_REQUIRED,
                "OWNER_APPROVAL_REQUIRED",
                message,
                commands
        );
    }

    public static DockerRequestDecision forbidden(String code, String message) {
        return new DockerRequestDecision(
                DockerRequestVerdict.FORBIDDEN,
                code,
                message,
                List.of()
        );
    }
}
