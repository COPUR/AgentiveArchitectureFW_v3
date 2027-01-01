package com.xbank.harness.governance.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable child backlog linkage record mapping a GitHub child issue (#1..#10)
 * under epic #11 to its canonical Kaneo XBF card, priority, workstream, release gate,
 * source documents, and validation evidence.
 */
public record EpicChildLink(
        int issueNumber,
        String kaneoCardKey,
        String priority,
        String workstream,
        PilotReleaseGate releaseGate,
        EpicChildStatus status,
        List<String> sourceDocuments,
        List<String> validationEvidence,
        String duplicateLinkNote
) {
    private static final Pattern KANEO_CARD_PATTERN = Pattern.compile("^XBF-\\d+$");
    private static final Pattern PRIORITY_PATTERN = Pattern.compile("^P[0-3]$");

    public EpicChildLink {
        if (issueNumber < 1 || issueNumber > 10) {
            throw new IllegalArgumentException("Epic #11 child issueNumber must be in range 1..10: " + issueNumber);
        }
        if (kaneoCardKey == null || !KANEO_CARD_PATTERN.matcher(kaneoCardKey.trim()).matches()) {
            throw new IllegalArgumentException("kaneoCardKey must match XBF-<n>: " + kaneoCardKey);
        }
        if (priority == null || !PRIORITY_PATTERN.matcher(priority.trim()).matches()) {
            throw new IllegalArgumentException("priority must be P0, P1, P2, or P3: " + priority);
        }
        if (workstream == null || workstream.isBlank()) {
            throw new IllegalArgumentException("workstream must not be blank for issue #" + issueNumber);
        }
        Objects.requireNonNull(releaseGate, "releaseGate must not be null.");
        Objects.requireNonNull(status, "status must not be null.");
        if (sourceDocuments == null || sourceDocuments.isEmpty() || sourceDocuments.stream().anyMatch(s -> s == null || s.isBlank())) {
            throw new IllegalArgumentException("sourceDocuments must contain at least one non-blank reference for issue #" + issueNumber);
        }
        List<String> cleanEvidence = validationEvidence == null
                ? List.of()
                : validationEvidence.stream().filter(s -> s != null && !s.isBlank()).map(String::trim).toList();
        if (status == EpicChildStatus.RECONCILED_DONE && cleanEvidence.isEmpty()) {
            throw new IllegalArgumentException(
                    "RECONCILED_DONE requires non-empty validationEvidence for issue #" + issueNumber + " (" + kaneoCardKey + ")");
        }
        kaneoCardKey = kaneoCardKey.trim();
        priority = priority.trim();
        workstream = workstream.trim();
        sourceDocuments = Collections.unmodifiableList(sourceDocuments.stream().map(String::trim).toList());
        validationEvidence = Collections.unmodifiableList(new ArrayList<>(cleanEvidence));
        duplicateLinkNote = duplicateLinkNote == null ? "" : duplicateLinkNote.trim();
    }

    public EpicChildLink withCompletedEvidence(List<String> evidence) {
        return new EpicChildLink(
                issueNumber,
                kaneoCardKey,
                priority,
                workstream,
                releaseGate,
                EpicChildStatus.RECONCILED_DONE,
                sourceDocuments,
                evidence,
                duplicateLinkNote
        );
    }
}
