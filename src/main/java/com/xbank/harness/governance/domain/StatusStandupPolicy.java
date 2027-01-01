package com.xbank.harness.governance.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure hexagonal domain policy governing the 2026-12-10 Agentive Enterprise Architecture
 * status standup (XBF-30) under [OPS-RULES]:
 * <ul>
 *   <li>Owning agents holding a WIP card post their 4-line reply to their own WIP card.</li>
 *   <li>Squads with no WIP card ("yok" or blank) post their 4-line reply to the standup card (XBF-30).</li>
 *   <li>Line 2 requires a verified GitHub PR URL + hex head SHA, or explicit "yok" / "bulunamadı".</li>
 *   <li>Done column transitions and fabricated decisions are strictly forbidden.</li>
 *   <li>Personal emails and host filesystem paths are rejected fail-closed.</li>
 *   <li>Re-submitting an identical reply is idempotent with zero duplicate comments or audit entries.</li>
 * </ul>
 */
public class StatusStandupPolicy {

    private static final Pattern CARD_KEY_PATTERN = Pattern.compile("^[A-Z][A-Z0-9]+-\\d+$");
    private static final Pattern PR_URL_PATTERN = Pattern.compile("^https://github\\.com/[^/\\s]+/[^/\\s]+/pull/\\d+$");
    private static final Pattern HEX_SHA_PATTERN = Pattern.compile("^[0-9a-fA-F]{7,40}$");
    private static final Pattern PII_OR_PATH_PATTERN = Pattern.compile(
            "(?:[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})|(?:(?:/home/|/Users/)[A-Za-z0-9._-]+)"
    );

    private final String standupDate;
    private final String standupCardKey;
    private final String facilitatorRole;
    private final Map<String, StandupCommentRecord> deduplicatedComments = new LinkedHashMap<>();
    private final List<String> auditLog = new ArrayList<>();

    public StatusStandupPolicy(
            String standupDate,
            String standupCardKey,
            String facilitatorRole,
            boolean allowDoneTransition
    ) {
        if (standupDate == null || standupDate.isBlank()) {
            throw new IllegalArgumentException("standupDate must not be blank.");
        }
        String normalizedStandupCard = normalizeCardKey(standupCardKey);
        if (normalizedStandupCard == null) {
            throw new IllegalArgumentException("standupCardKey must be a valid card key (e.g. XBF-30).");
        }
        if (facilitatorRole == null || facilitatorRole.isBlank()) {
            throw new IllegalArgumentException("facilitatorRole must not be blank.");
        }
        if (allowDoneTransition) {
            throw new IllegalArgumentException("OPS-RULES forbids enabling Done transitions during standup.");
        }
        this.standupDate = standupDate.trim();
        this.standupCardKey = normalizedStandupCard;
        this.facilitatorRole = facilitatorRole.trim().toLowerCase(Locale.ROOT);
    }

    public StandupEvaluationResult submitReply(StandupReply reply) {
        if (reply == null
                || isBlank(reply.actorRole())
                || isBlank(reply.sinceLastStandup())
                || isBlank(reply.nextAction())
                || isBlank(reply.blocker())) {
            return StandupEvaluationResult.reject(
                    "INCOMPLETE_STANDUP_REPLY",
                    "Standup reply requires non-blank actorRole and all four standup lines."
            );
        }

        if (reply.requestedDoneTransition()) {
            return StandupEvaluationResult.reject(
                    "DONE_TRANSITION_FORBIDDEN_IN_STANDUP",
                    "Done column transitions are forbidden during standup per [OPS-RULES]."
            );
        }

        if (reply.fabricatedDecision()) {
            return StandupEvaluationResult.reject(
                    "DECISION_FABRICATION_FORBIDDEN",
                    "Fabricating Product Owner or architecture decisions during standup is forbidden."
            );
        }

        if (containsPiiOrHostPath(reply.actorRole())
                || containsPiiOrHostPath(reply.sinceLastStandup())
                || containsPiiOrHostPath(reply.pullRequestUrl())
                || containsPiiOrHostPath(reply.nextAction())
                || containsPiiOrHostPath(reply.blocker())) {
            return StandupEvaluationResult.reject(
                    "PII_LEAK_FORBIDDEN",
                    "Standup replies must use logical roles only and never include personal emails or host paths."
            );
        }

        String normalizedActor = reply.actorRole().trim().toLowerCase(Locale.ROOT);
        String heldCardDisplay;
        String targetCardKey;
        if (isNoWip(reply.heldWipCardKey())) {
            heldCardDisplay = "yok";
            targetCardKey = standupCardKey;
        } else {
            String normalizedWip = normalizeCardKey(reply.heldWipCardKey());
            if (normalizedWip == null) {
                return StandupEvaluationResult.reject(
                        "CARD_TAG_REQUIRED",
                        "heldWipCardKey must be a valid card key (e.g. XBF-28) or 'yok'."
                );
            }
            heldCardDisplay = normalizedWip;
            targetCardKey = normalizedWip;
        }

        String verifiedWorkLine = resolveVerifiedWorkLine(reply);
        if (verifiedWorkLine == null) {
            return StandupEvaluationResult.reject(
                    "UNVERIFIED_EVIDENCE_FORBIDDEN",
                    "Line 2 requires a valid GitHub PR URL + hex head SHA, or explicit 'yok' / 'bulunamadı'."
            );
        }

        String formattedComment = String.join("\n",
                "1. Tuttuğum kart: " + heldCardDisplay,
                "2. Son standup'tan beri yaptığım: " + verifiedWorkLine,
                "3. Sıradaki: " + reply.nextAction().trim(),
                "4. Engel: " + reply.blocker().trim()
        );

        String dedupeKey = standupDate + "|" + normalizedActor + "|" + targetCardKey + "|" + formattedComment;
        StandupCommentRecord existing = deduplicatedComments.get(dedupeKey);
        if (existing != null) {
            return StandupEvaluationResult.idempotentAllow(
                    targetCardKey,
                    "Identical standup reply already recorded for " + normalizedActor + " on " + targetCardKey + ".",
                    existing
            );
        }

        StandupCommentRecord record = new StandupCommentRecord(
                standupDate,
                standupCardKey,
                targetCardKey,
                normalizedActor,
                formattedComment,
                0
        );
        deduplicatedComments.put(dedupeKey, record);
        auditLog.add("STANDUP|" + standupDate + "|" + normalizedActor + "|" + targetCardKey + "|DONE_TRANSITIONS=0");

        return StandupEvaluationResult.allow(
                targetCardKey,
                "Standup reply accepted and routed to " + targetCardKey + " with 0 Done transitions.",
                record
        );
    }

    public String renderStandupSummaryMarkdown() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Status Standup Digest — ").append(standupDate).append("\n\n");
        sb.append("- **Standup Card**: `").append(standupCardKey).append("`\n");
        sb.append("- **Facilitator Role**: `").append(facilitatorRole).append("`\n");
        sb.append("- **Done transitions**: 0\n\n");
        sb.append("Done transitions: 0\n\n");

        if (deduplicatedComments.isEmpty()) {
            sb.append("bulunamadı\n");
            return sb.toString();
        }

        for (StandupCommentRecord entry : deduplicatedComments.values()) {
            sb.append("## Target Card: ").append(entry.targetCardKey())
                    .append(" (Actor: ").append(entry.actorRole()).append(")\n");
            sb.append(entry.formattedFourLineComment()).append("\n\n");
        }
        return sb.toString();
    }

    public List<StandupCommentRecord> recordedComments() {
        return Collections.unmodifiableList(new ArrayList<>(deduplicatedComments.values()));
    }

    public List<String> auditTrail() {
        return Collections.unmodifiableList(auditLog);
    }

    private static String resolveVerifiedWorkLine(StandupReply reply) {
        String raw = reply.sinceLastStandup().trim();
        String lower = raw.toLowerCase(Locale.ROOT);
        boolean hasPr = !isBlank(reply.pullRequestUrl());
        boolean hasSha = !isBlank(reply.headCommitSha());

        if (!hasPr && !hasSha) {
            if ("yok".equals(lower) || "bulunamadı".equals(lower) || "bulunamadi".equals(lower)) {
                return "yok".equals(lower) ? "yok" : "bulunamadı";
            }
            return null;
        }
        if (!hasPr || !hasSha) {
            return null;
        }
        String prUrl = reply.pullRequestUrl().trim();
        String sha = reply.headCommitSha().trim();
        if (!PR_URL_PATTERN.matcher(prUrl).matches() || !HEX_SHA_PATTERN.matcher(sha).matches()) {
            return null;
        }
        return prUrl + " (head SHA: " + sha + ")";
    }

    private static boolean isNoWip(String heldWipCardKey) {
        if (heldWipCardKey == null || heldWipCardKey.isBlank()) {
            return true;
        }
        String lower = heldWipCardKey.trim().toLowerCase(Locale.ROOT);
        return "yok".equals(lower) || "none".equals(lower);
    }

    private static String normalizeCardKey(String cardKey) {
        if (cardKey == null) {
            return null;
        }
        String norm = cardKey.trim().toUpperCase(Locale.ROOT);
        return CARD_KEY_PATTERN.matcher(norm).matches() ? norm : null;
    }

    private static boolean containsPiiOrHostPath(String text) {
        return text != null && PII_OR_PATH_PATTERN.matcher(text).find();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
