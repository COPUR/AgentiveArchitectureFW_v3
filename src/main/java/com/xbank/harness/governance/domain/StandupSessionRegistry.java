package com.xbank.harness.governance.domain;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Pure hexagonal domain registry managing multiple daily Agentive Enterprise Architecture
 * status standup sessions (e.g. {@code 2026-12-10 -> XBF-30}, {@code 2026-12-11 -> XBF-31})
 * and computing verifiable cross-day WIP carryover deltas under [OPS-RULES].
 */
public class StandupSessionRegistry {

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
