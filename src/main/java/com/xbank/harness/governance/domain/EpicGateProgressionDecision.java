package com.xbank.harness.governance.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Deterministic result evaluating whether capability expansion may advance to a target release gate.
 */
public record EpicGateProgressionDecision(
        PilotReleaseGate targetGate,
        boolean allowed,
        List<Integer> blockingIssues,
        String reason
) {
    public EpicGateProgressionDecision {
        Objects.requireNonNull(targetGate, "targetGate must not be null.");
        blockingIssues = blockingIssues == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(blockingIssues));
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason must not be blank.");
        }
    }
}
