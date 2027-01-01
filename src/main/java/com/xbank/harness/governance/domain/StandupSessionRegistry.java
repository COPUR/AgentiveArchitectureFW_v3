package com.xbank.harness.governance.domain;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
