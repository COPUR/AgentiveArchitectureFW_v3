package com.xbank.harness.observability;

import java.time.Clock;
import java.time.Instant;

public record EpochTimestamp(long epochMillis, long epochSeconds, Instant instant) {

    public static EpochTimestamp now() {
        return now(Clock.systemUTC());
    }

    public static EpochTimestamp now(Clock clock) {
        Instant instant = clock.instant();
        return new EpochTimestamp(instant.toEpochMilli(), instant.getEpochSecond(), instant);
    }
}
