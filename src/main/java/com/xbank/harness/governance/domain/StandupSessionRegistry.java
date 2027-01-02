package com.xbank.harness.governance.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Pure hexagonal domain registry managing multiple daily Agentive Enterprise Architecture
 * status standup sessions (e.g. {@code 2026-12-03 -> XBF-7}, {@code 2026-12-10 -> XBF-30},
 * {@code 2026-12-11 -> XBF-31}) and computing verifiable cross-day WIP carryover deltas under [OPS-RULES].
 */
public class StandupSessionRegistry {

    private static final Pattern PR_SHA_PATTERN = Pattern.compile(
            "(https://github\\.com/[^\\s)]+)\\s*\\(head SHA:\\s*([0-9a-fA-F]{7,40})\\)"
    );

    private final String facilitatorRole;
    private final Map<String, SessionEntry> sessionsByDate = new LinkedHashMap<>();
    private final Set<String> registeredCardKeys = new HashSet<>();

    private record SessionEntry(StandupSessionDescriptor descriptor, StatusStandupPolicy policy) {
    }

    public StandupSessionRegistry(String facilitatorRole) {
        if (facilitatorRole == null || facilitatorRole.isBlank()) {
            throw new IllegalArgumentException("facilitatorRole must not be blank.");
        }
        this.facilitatorRole = facilitatorRole.trim().toLowerCase(Locale.ROOT);
    }

    public void registerSession(StandupSessionDescriptor descriptor) {
        if (descriptor == null) {
            throw new IllegalArgumentException("descriptor must not be null.");
        }
        if (sessionsByDate.containsKey(descriptor.standupDate())) {
            throw new IllegalArgumentException("Duplicate standup session date: " + descriptor.standupDate());
        }
        if (registeredCardKeys.contains(descriptor.standupCardKey())) {
            throw new IllegalArgumentException("Duplicate standup card key: " + descriptor.standupCardKey());
        }
        StatusStandupPolicy policy = new StatusStandupPolicy(
                descriptor.standupDate(),
                descriptor.standupCardKey(),
                facilitatorRole,
                false
        );
        sessionsByDate.put(descriptor.standupDate(), new SessionEntry(descriptor, policy));
        registeredCardKeys.add(descriptor.standupCardKey());
    }

    public StandupEvaluationResult submitReply(String standupDate, StandupReply reply) {
        return requireSession(standupDate).policy().submitReply(reply);
    }

    public StandupCarryoverDelta computeCarryoverDelta(String previousDate, String currentDate) {
        SessionEntry previous = requireSession(previousDate);
        SessionEntry current = requireSession(currentDate);

        Set<String> prevWipCards = activeWipCards(previous);
        Set<String> currWipCards = activeWipCards(current);

        List<String> continuedWipCards = currWipCards.stream()
                .filter(prevWipCards::contains)
                .sorted()
                .toList();

        List<String> newlyActiveWipCards = currWipCards.stream()
                .filter(card -> !prevWipCards.contains(card))
                .sorted()
                .toList();

        Set<String> prevActors = previous.policy().recordedComments().stream()
                .map(StandupCommentRecord::actorRole)
                .collect(Collectors.toSet());

        Set<String> currActors = current.policy().recordedComments().stream()
                .map(StandupCommentRecord::actorRole)
                .collect(Collectors.toSet());

        List<String> missingActors = prevActors.stream()
                .filter(actor -> !currActors.contains(actor))
                .sorted()
                .toList();

        return new StandupCarryoverDelta(
                previous.descriptor().standupDate(),
                current.descriptor().standupDate(),
                continuedWipCards,
                newlyActiveWipCards,
                missingActors,
                "bulunamadı",
                0
        );
    }

    public StandupRosterAuditReport auditSessionRoster(
            String standupDate,
            String previousDate,
            List<String> expectedActorRoles
    ) {
        SessionEntry current = requireSession(standupDate);
        if (expectedActorRoles == null || expectedActorRoles.isEmpty()) {
            throw new IllegalArgumentException("expectedActorRoles must not be empty.");
        }
        Set<String> normalizedExpected = new TreeSet<>();
        for (String role : expectedActorRoles) {
            if (role == null || role.isBlank()) {
                throw new IllegalArgumentException("expectedActorRoles must not contain blank entries.");
            }
            normalizedExpected.add(role.trim().toLowerCase(Locale.ROOT));
        }

        List<String> carriedOverWip = (previousDate != null && !previousDate.isBlank())
                ? computeCarryoverDelta(previousDate, standupDate).continuedWipCards()
                : List.of();

        String standupCard = current.descriptor().standupCardKey();
        List<StandupCommentRecord> comments = current.policy().recordedComments();

        Set<String> reportedActors = new TreeSet<>();
        Set<String> idleSquads = new TreeSet<>();
        Map<String, String> activeBlockers = new TreeMap<>();

        for (StandupCommentRecord record : comments) {
            reportedActors.add(record.actorRole());
            if (standupCard.equals(record.targetCardKey())) {
                idleSquads.add(record.actorRole());
            }
            String blocker = extractActiveBlocker(record.formattedFourLineComment());
            if (blocker != null) {
                activeBlockers.put(record.targetCardKey(), blocker);
            }
        }

        List<String> missingActors = normalizedExpected.stream()
                .filter(actor -> !reportedActors.contains(actor))
                .toList();

        return new StandupRosterAuditReport(
                current.descriptor().standupDate(),
                standupCard,
                List.copyOf(reportedActors),
                missingActors,
                "bulunamadı",
                List.copyOf(idleSquads),
                carriedOverWip,
                activeBlockers,
                0
        );
    }

    private static String extractActiveBlocker(String formattedComment) {
        for (String line : formattedComment.split("\\R")) {
            if (line.startsWith("4. Engel: ")) {
                String value = line.substring("4. Engel: ".length()).trim();
                String lower = value.toLowerCase(Locale.ROOT);
                if (!value.isEmpty()
                        && !"yok".equals(lower)
                        && !"none".equals(lower)
                        && !"bulunamadı".equals(lower)
                        && !"bulunamadi".equals(lower)) {
                    return value;
                }
            }
        }
        return null;
    }

    public StandupContinuityReport buildContinuityReport(
            String fromDate,
            String toDate,
            int staleWipThresholdDays,
            List<String> expectedActorRoles
    ) {
        SessionEntry startEntry = requireSession(fromDate);
        SessionEntry endEntry = requireSession(toDate);
        LocalDate start = LocalDate.parse(startEntry.descriptor().standupDate());
        LocalDate end = LocalDate.parse(endEntry.descriptor().standupDate());
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("toDate must not precede fromDate.");
        }
        if (staleWipThresholdDays < 1) {
            throw new IllegalArgumentException("staleWipThresholdDays must be >= 1.");
        }
        if (expectedActorRoles == null || expectedActorRoles.isEmpty()) {
            throw new IllegalArgumentException("expectedActorRoles must not be empty.");
        }
        Set<String> normalizedExpected = new TreeSet<>();
        for (String role : expectedActorRoles) {
            if (role == null || role.isBlank()) {
                throw new IllegalArgumentException("expectedActorRoles must not contain blank entries.");
            }
            normalizedExpected.add(role.trim().toLowerCase(Locale.ROOT));
        }

        List<SessionEntry> windowSessions = sessionsByDate.values().stream()
                .filter(entry -> {
                    LocalDate d = LocalDate.parse(entry.descriptor().standupDate());
                    return !d.isBefore(start) && !d.isAfter(end);
                })
                .sorted(Comparator.comparing(entry -> LocalDate.parse(entry.descriptor().standupDate())))
                .toList();

        List<String> sessionCardKeys = windowSessions.stream()
                .map(entry -> entry.descriptor().standupCardKey())
                .toList();

        Map<String, LocalDate> firstSeenWipDate = new HashMap<>();
        Map<String, Integer> verifiedPrCounts = new TreeMap<>();

        for (SessionEntry entry : windowSessions) {
            LocalDate sessionDate = LocalDate.parse(entry.descriptor().standupDate());
            String standupCard = entry.descriptor().standupCardKey();
            for (StandupCommentRecord record : entry.policy().recordedComments()) {
                if (!standupCard.equals(record.targetCardKey())) {
                    firstSeenWipDate.putIfAbsent(record.targetCardKey(), sessionDate);
                }
                if (hasVerifiedPrEvidence(record.formattedFourLineComment())) {
                    verifiedPrCounts.merge(record.actorRole(), 1, Integer::sum);
                }
            }
        }

        Set<String> endActiveWip = activeWipCards(endEntry);
        List<String> staleWipCards = endActiveWip.stream()
                .filter(card -> {
                    LocalDate first = firstSeenWipDate.get(card);
                    return first != null && ChronoUnit.DAYS.between(first, end) >= staleWipThresholdDays;
                })
                .sorted()
                .toList();

        Set<String> endReportedActors = new TreeSet<>();
        List<String> persistentBlockers = new ArrayList<>();
        for (StandupCommentRecord record : endEntry.policy().recordedComments()) {
            endReportedActors.add(record.actorRole());
            String blocker = extractActiveBlocker(record.formattedFourLineComment());
            if (blocker != null) {
                persistentBlockers.add(record.targetCardKey() + ": " + blocker);
            }
        }
        persistentBlockers.sort(String::compareTo);

        List<String> silentActors = normalizedExpected.stream()
                .filter(actor -> !endReportedActors.contains(actor))
                .toList();

        return new StandupContinuityReport(
                startEntry.descriptor().standupDate(),
                endEntry.descriptor().standupDate(),
                ChronoUnit.DAYS.between(start, end),
                staleWipThresholdDays,
                sessionCardKeys,
                staleWipCards,
                persistentBlockers,
                verifiedPrCounts,
                silentActors,
                "bulunamadı",
                0
        );
    }

    public StandupCadenceScorecard buildCadenceScorecard(
            String fromDate,
            String toDate,
            List<String> expectedActorRoles
    ) {
        SessionEntry startEntry = requireSession(fromDate);
        SessionEntry endEntry = requireSession(toDate);
        LocalDate start = LocalDate.parse(startEntry.descriptor().standupDate());
        LocalDate end = LocalDate.parse(endEntry.descriptor().standupDate());
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("toDate must not precede fromDate.");
        }
        if (expectedActorRoles == null || expectedActorRoles.isEmpty()) {
            throw new IllegalArgumentException("expectedActorRoles must not be empty.");
        }
        Set<String> normalizedExpected = new TreeSet<>();
        for (String role : expectedActorRoles) {
            if (role == null || role.isBlank()) {
                throw new IllegalArgumentException("expectedActorRoles must not contain blank entries.");
            }
            normalizedExpected.add(role.trim().toLowerCase(Locale.ROOT));
        }

        List<SessionEntry> windowSessions = sessionsByDate.values().stream()
                .filter(entry -> {
                    LocalDate d = LocalDate.parse(entry.descriptor().standupDate());
                    return !d.isBefore(start) && !d.isAfter(end);
                })
                .sorted(Comparator.comparing(entry -> LocalDate.parse(entry.descriptor().standupDate())))
                .toList();

        List<String> sessionCardKeys = windowSessions.stream()
                .map(entry -> entry.descriptor().standupCardKey())
                .toList();

        int totalReplies = 0;
        int wipReplies = 0;
        int idleReplies = 0;
        int verifiedReplies = 0;
        Map<String, Integer> blockerSessionsByCard = new TreeMap<>();

        for (SessionEntry entry : windowSessions) {
            String standupCard = entry.descriptor().standupCardKey();
            Set<String> blockedCardsInSession = new HashSet<>();
            for (StandupCommentRecord record : entry.policy().recordedComments()) {
                totalReplies++;
                if (standupCard.equals(record.targetCardKey())) {
                    idleReplies++;
                } else {
                    wipReplies++;
                }
                if (hasVerifiedPrEvidence(record.formattedFourLineComment())) {
                    verifiedReplies++;
                }
                if (extractActiveBlocker(record.formattedFourLineComment()) != null) {
                    blockedCardsInSession.add(record.targetCardKey());
                }
            }
            for (String blockedCard : blockedCardsInSession) {
                blockerSessionsByCard.merge(blockedCard, 1, Integer::sum);
            }
        }

        Map<String, Integer> chronicBlockersByCard = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : blockerSessionsByCard.entrySet()) {
            if (entry.getValue() >= 2) {
                chronicBlockersByCard.put(entry.getKey(), entry.getValue());
            }
        }

        Set<String> endReportedActors = endEntry.policy().recordedComments().stream()
                .map(StandupCommentRecord::actorRole)
                .collect(Collectors.toSet());

        List<String> unresponsiveExpectedActors = normalizedExpected.stream()
                .filter(actor -> !endReportedActors.contains(actor))
                .toList();

        return new StandupCadenceScorecard(
                startEntry.descriptor().standupDate(),
                endEntry.descriptor().standupDate(),
                sessionCardKeys.size(),
                sessionCardKeys,
                totalReplies,
                wipReplies,
                idleReplies,
                verifiedReplies,
                totalReplies - verifiedReplies,
                chronicBlockersByCard,
                unresponsiveExpectedActors,
                "bulunamadı",
                0
        );
    }

    public boolean isStandupCardClosable(String cardKey) {
        if (cardKey == null || cardKey.isBlank()) {
            return true;
        }
        return !registeredCardKeys.contains(cardKey.trim().toUpperCase(Locale.ROOT));
    }

    public void assertStandupCardCannotBeClosed(String cardKey) {
        if (!isStandupCardClosable(cardKey)) {
            throw new IllegalStateException(
                    "NON_CLOSABLE_STANDUP_CARD_FORBIDDEN: standing tribe status card '"
                            + cardKey.trim().toUpperCase(Locale.ROOT)
                            + "' is not a closable work item."
            );
        }
    }

    public StandupReadOnlyEvidenceAudit auditReadOnlyEvidence(
            String standupDate,
            Map<String, String> verifiedPrUrlToSha,
            String verificationTimezone
    ) {
        SessionEntry entry = requireSession(standupDate);
        if (verifiedPrUrlToSha == null) {
            throw new IllegalArgumentException("verifiedPrUrlToSha must not be null.");
        }
        if (verificationTimezone == null || verificationTimezone.isBlank()) {
            throw new IllegalArgumentException("verificationTimezone must not be blank.");
        }
        Map<String, String> normalizedSnapshot = new HashMap<>();
        for (Map.Entry<String, String> e : verifiedPrUrlToSha.entrySet()) {
            if (e.getKey() == null || e.getKey().isBlank() || e.getValue() == null || e.getValue().isBlank()) {
                throw new IllegalArgumentException("verifiedPrUrlToSha must not contain blank PR URLs or SHAs.");
            }
            normalizedSnapshot.put(e.getKey().trim(), e.getValue().trim().toLowerCase(Locale.ROOT));
        }

        Map<String, String> verifiedByActor = new TreeMap<>();
        Map<String, String> unverifiedByActor = new TreeMap<>();
        Set<String> noWorkActors = new TreeSet<>();

        for (StandupCommentRecord record : entry.policy().recordedComments()) {
            String[] prAndSha = extractPrUrlAndSha(record.formattedFourLineComment());
            if (prAndSha == null) {
                noWorkActors.add(record.actorRole());
                continue;
            }
            String prUrl = prAndSha[0];
            String sha = prAndSha[1].toLowerCase(Locale.ROOT);
            String confirmedSha = normalizedSnapshot.get(prUrl);
            if (confirmedSha != null && confirmedSha.equals(sha)) {
                verifiedByActor.put(record.actorRole(), prUrl + " (head SHA: " + sha + ")");
            } else {
                unverifiedByActor.put(record.actorRole(), "bulunamadı");
            }
        }

        return new StandupReadOnlyEvidenceAudit(
                entry.descriptor().standupDate(),
                entry.descriptor().standupCardKey(),
                verificationTimezone,
                true,
                false,
                0,
                0,
                verifiedByActor,
                unverifiedByActor,
                List.copyOf(noWorkActors),
                "bulunamadı"
        );
    }

    public StandupYearEndHandover buildYearEndHandover(
            String fromDate,
            String closingDate,
            int targetRolloverYear,
            List<String> expectedActorRoles,
            int doraDeploymentCount,
            long doraTotalTokens,
            double doraTotalCostUsd
    ) {
        SessionEntry startEntry = requireSession(fromDate);
        SessionEntry endEntry = requireSession(closingDate);
        LocalDate start = LocalDate.parse(startEntry.descriptor().standupDate());
        LocalDate end = LocalDate.parse(endEntry.descriptor().standupDate());
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("closingDate must not precede fromDate.");
        }
        if (targetRolloverYear <= end.getYear()) {
            throw new IllegalArgumentException("targetRolloverYear must be strictly greater than closingDate year.");
        }
        if (expectedActorRoles == null || expectedActorRoles.isEmpty()) {
            throw new IllegalArgumentException("expectedActorRoles must not be empty.");
        }
        Set<String> normalizedExpected = new TreeSet<>();
        for (String role : expectedActorRoles) {
            if (role == null || role.isBlank()) {
                throw new IllegalArgumentException("expectedActorRoles must not contain blank entries.");
            }
            normalizedExpected.add(role.trim().toLowerCase(Locale.ROOT));
        }

        List<SessionEntry> windowSessions = sessionsByDate.values().stream()
                .filter(entry -> {
                    LocalDate d = LocalDate.parse(entry.descriptor().standupDate());
                    return !d.isBefore(start) && !d.isAfter(end);
                })
                .sorted(Comparator.comparing(entry -> LocalDate.parse(entry.descriptor().standupDate())))
                .toList();

        List<String> sessionCardKeys = windowSessions.stream()
                .map(entry -> entry.descriptor().standupCardKey())
                .toList();

        List<String> carriedOverWip = activeWipCards(endEntry).stream().sorted().toList();

        Map<String, String> unresolvedBlockers = new TreeMap<>();
        for (StandupCommentRecord record : endEntry.policy().recordedComments()) {
            String blocker = extractActiveBlocker(record.formattedFourLineComment());
            if (blocker != null) {
                unresolvedBlockers.put(record.targetCardKey(), blocker);
            }
        }

        Set<String> endReportedActors = endEntry.policy().recordedComments().stream()
                .map(StandupCommentRecord::actorRole)
                .collect(Collectors.toSet());

        List<String> silentExpectedActors = normalizedExpected.stream()
                .filter(actor -> !endReportedActors.contains(actor))
                .toList();

        return new StandupYearEndHandover(
                startEntry.descriptor().standupDate(),
                endEntry.descriptor().standupDate(),
                endEntry.descriptor().standupCardKey(),
                targetRolloverYear,
                sessionCardKeys.size(),
                sessionCardKeys,
                carriedOverWip,
                unresolvedBlockers,
                silentExpectedActors,
                "bulunamadı",
                0,
                false,
                false,
                doraDeploymentCount,
                doraTotalTokens,
                doraTotalCostUsd
        );
    }

    private static String[] extractPrUrlAndSha(String formattedComment) {
        for (String line : formattedComment.split("\\R")) {
            if (line.startsWith("2. Son standup'tan beri yaptığım: ")) {
                Matcher matcher = PR_SHA_PATTERN.matcher(line);
                if (matcher.find()) {
                    return new String[]{matcher.group(1).trim(), matcher.group(2).trim()};
                }
            }
        }
        return null;
    }

    private static boolean hasVerifiedPrEvidence(String formattedComment) {
        for (String line : formattedComment.split("\\R")) {
            if (line.startsWith("2. Son standup'tan beri yaptığım: ")) {
                return line.contains("https://github.com/") && line.contains("(head SHA:");
            }
        }
        return false;
    }

    public String renderSessionDigest(String standupDate) {
        return requireSession(standupDate).policy().renderStandupSummaryMarkdown();
    }

    public List<StandupCommentRecord> recordedComments(String standupDate) {
        return requireSession(standupDate).policy().recordedComments();
    }

    public String cardKeyForDate(String standupDate) {
        return requireSession(standupDate).descriptor().standupCardKey();
    }

    public boolean hasSession(String standupDate) {
        return standupDate != null && sessionsByDate.containsKey(standupDate.trim());
    }

    public List<StandupSessionDescriptor> registeredSessions() {
        return sessionsByDate.values().stream()
                .map(SessionEntry::descriptor)
                .toList();
    }

    private static Set<String> activeWipCards(SessionEntry entry) {
        String standupCard = entry.descriptor().standupCardKey();
        return entry.policy().recordedComments().stream()
                .map(StandupCommentRecord::targetCardKey)
                .filter(target -> !standupCard.equals(target))
                .collect(Collectors.toSet());
    }

    private SessionEntry requireSession(String standupDate) {
        if (standupDate == null || standupDate.isBlank()) {
            throw new IllegalArgumentException("standupDate must not be blank.");
        }
        SessionEntry entry = sessionsByDate.get(standupDate.trim());
        if (entry == null) {
            throw new IllegalArgumentException("Unregistered standup session date: " + standupDate);
        }
        return entry;
    }
}
