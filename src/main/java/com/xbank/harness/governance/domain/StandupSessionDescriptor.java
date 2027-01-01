package com.xbank.harness.governance.domain;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Immutable descriptor binding an ISO-8601 standup date (YYYY-MM-DD) to its governed
 * standup Kaneo card key (e.g. {@code 2026-12-11 -> XBF-31}).
 */
public record StandupSessionDescriptor(String standupDate, String standupCardKey) {

    private static final Pattern CARD_KEY_PATTERN = Pattern.compile("^[A-Z][A-Z0-9]+-\\d+$");

    public StandupSessionDescriptor {
        if (standupDate == null || standupDate.isBlank()) {
            throw new IllegalArgumentException("standupDate must not be blank.");
        }
        String normalizedDate = standupDate.trim();
        try {
            LocalDate.parse(normalizedDate);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("standupDate must be a valid ISO-8601 date (YYYY-MM-DD): " + standupDate, ex);
        }
        String normalizedCard = standupCardKey == null ? "" : standupCardKey.trim().toUpperCase(Locale.ROOT);
        if (!CARD_KEY_PATTERN.matcher(normalizedCard).matches()) {
            throw new IllegalArgumentException("standupCardKey must be a valid card key (e.g. XBF-31): " + standupCardKey);
        }
        standupDate = normalizedDate;
        standupCardKey = normalizedCard;
    }
}
