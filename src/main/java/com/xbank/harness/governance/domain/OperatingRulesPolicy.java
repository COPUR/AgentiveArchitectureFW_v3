package com.xbank.harness.governance.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure domain enforcement engine for Agentive Enterprise Architecture operating rules (XBF-1):
 * Rule 1: Card tag required on branch and PR title.
 * Rule 2: Pull workflow with WIP <= configured limit (default 2) per actor.
 * Rule 3: Final Done column restricted to CI/CD and PO roles.
 * Rule 4: PR URL, hex head SHA, and structured audit comment required for In Review.
 * Rule 5: Direct pushes to protected branches (main/master) forbidden.
 */
public class OperatingRulesPolicy {

    private static final Pattern CARD_KEY_PATTERN = Pattern.compile("^[A-Z][A-Z0-9]+-\\d+$");

    private final OperatingRulesConfig config;
    private final Map<String, Set<String>> activeWipByActor = new HashMap<>();
    private final Map<String, String> cardColumn = new HashMap<>();
    private final Map<String, String> cardOwner = new HashMap<>();
    private final List<String> auditLog = new ArrayList<>();

    public OperatingRulesPolicy(OperatingRulesConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("OperatingRulesConfig must not be null");
        }
        this.config = config;
    }

    public RuleEvaluationResult validateBranchAndPr(String cardKey, String branchName, String prTitle) {
        String normCard = normalizeCardKey(cardKey);
        if (normCard == null) {
            return RuleEvaluationResult.reject("CARD_TAG_REQUIRED", "Valid card key (e.g. XBF-1) is required.");
        }
        if (branchName == null || !containsCardTag(branchName, normCard)) {
            return RuleEvaluationResult.reject("CARD_TAG_REQUIRED", "Branch name must carry card tag " + normCard);
        }
        if (prTitle == null || !containsCardTag(prTitle, normCard)) {
            return RuleEvaluationResult.reject("CARD_TAG_REQUIRED", "Pull request title must carry card tag " + normCard);
        }
        return RuleEvaluationResult.allow("Branch and pull request carry valid card tag " + normCard);
    }

    public RuleEvaluationResult claimCard(String actorRole, String cardKey) {
        String normActor = normalizeRole(actorRole);
        String normCard = normalizeCardKey(cardKey);
        if (normActor == null || normCard == null) {
            return RuleEvaluationResult.reject("CARD_TAG_REQUIRED", "Actor role and valid card key are required.");
        }
        Set<String> held = activeWipByActor.computeIfAbsent(normActor, k -> new HashSet<>());
        if (held.contains(normCard)) {
            return RuleEvaluationResult.idempotentAllow("Card " + normCard + " already claimed by " + normActor);
        }
        if (held.size() >= config.wipLimit()) {
            return RuleEvaluationResult.reject(
                    "WIP_LIMIT_EXCEEDED",
                    "Actor " + normActor + " already holds " + held.size() + "/" + config.wipLimit() + " active cards.");
        }
        held.add(normCard);
        cardOwner.put(normCard, normActor);
        cardColumn.put(normCard, "In Progress");
        auditLog.add("CLAIM|" + normActor + "|" + normCard + "|Claimed->Working");
        return RuleEvaluationResult.allow("Card " + normCard + " claimed by " + normActor);
    }

    public RuleEvaluationResult moveToInReview(String actorRole, String cardKey, ReviewEvidence evidence) {
        String normActor = normalizeRole(actorRole);
        String normCard = normalizeCardKey(cardKey);
        if (normActor == null || normCard == null || evidence == null || !evidence.isValidForCard(normCard)) {
            return RuleEvaluationResult.reject(
                    "REVIEW_EVIDENCE_INCOMPLETE",
                    "In Review requires valid PR URL, hex head SHA, and complete structured audit comment.");
        }
        if ("In Review".equals(cardColumn.get(normCard))) {
            return RuleEvaluationResult.idempotentAllow("Card " + normCard + " is already in In Review.");
        }
        cardColumn.put(normCard, "In Review");
        auditLog.add("IN_REVIEW|" + normActor + "|" + normCard + "|" + evidence.pullRequestUrl() + "|" + evidence.headCommitSha());
        return RuleEvaluationResult.allow("Card " + normCard + " moved to In Review with verified evidence.");
    }

    public RuleEvaluationResult moveToDone(String actorRole, String cardKey) {
        String normActor = normalizeRole(actorRole);
        String normCard = normalizeCardKey(cardKey);
        if (normActor == null || normCard == null) {
            return RuleEvaluationResult.reject("CARD_TAG_REQUIRED", "Actor role and valid card key are required.");
        }
        if (config.restrictFinalColumns() && !config.finalColumnApproverRoles().contains(normActor)) {
            return RuleEvaluationResult.reject(
                    "FINAL_COLUMN_RESTRICTED",
                    "Role " + normActor + " cannot move " + normCard + " to Done; only CI/CD or PO may close Done.");
        }
        if ("Done".equals(cardColumn.get(normCard))) {
            return RuleEvaluationResult.idempotentAllow("Card " + normCard + " is already Done.");
        }
        cardColumn.put(normCard, "Done");
        String owner = cardOwner.get(normCard);
        if (owner != null) {
            activeWipByActor.getOrDefault(owner, Set.of()).remove(normCard);
        }
        auditLog.add("DONE|" + normActor + "|" + normCard + "|In Review->Done");
        return RuleEvaluationResult.allow("Card " + normCard + " moved to Done by " + normActor);
    }

    public RuleEvaluationResult validatePushTarget(String branchName) {
        if (branchName == null || branchName.isBlank()) {
            return RuleEvaluationResult.reject("DIRECT_PUSH_TO_MAIN_FORBIDDEN", "Target branch must not be blank.");
        }
        String norm = branchName.trim().toLowerCase(Locale.ROOT);
        if (config.protectedBranches().contains(norm)) {
            return RuleEvaluationResult.reject(
                    "DIRECT_PUSH_TO_MAIN_FORBIDDEN",
                    "Direct push to protected branch '" + branchName + "' is forbidden; open a pull request.");
        }
        return RuleEvaluationResult.allow("Push to feature branch '" + branchName + "' is allowed.");
    }

    public int activeWipCount(String actorRole) {
        String normActor = normalizeRole(actorRole);
        if (normActor == null) {
            return 0;
        }
        return activeWipByActor.getOrDefault(normActor, Set.of()).size();
    }

    public List<String> auditTrail() {
        return Collections.unmodifiableList(auditLog);
    }

    private static boolean containsCardTag(String text, String normCard) {
        String lower = text.toLowerCase(Locale.ROOT);
        String hyphenForm = normCard.toLowerCase(Locale.ROOT);
        String underscoreForm = hyphenForm.replace('-', '_');
        return lower.contains(hyphenForm) || lower.contains(underscoreForm);
    }

    private static String normalizeCardKey(String cardKey) {
        if (cardKey == null) {
            return null;
        }
        String norm = cardKey.trim().toUpperCase(Locale.ROOT);
        return CARD_KEY_PATTERN.matcher(norm).matches() ? norm : null;
    }

    private static String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        return role.trim().toLowerCase(Locale.ROOT);
    }
}
