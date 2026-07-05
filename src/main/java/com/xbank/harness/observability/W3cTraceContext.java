package com.xbank.harness.observability;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record W3cTraceContext(String traceparent, String tracestate) {
    public static final String TRACEPARENT_HEADER = "traceparent";
    public static final String TRACESTATE_HEADER = "tracestate";

    private static final Pattern TRACEPARENT_PATTERN = Pattern.compile(
            "^00-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}$");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();
    private static final String DEFAULT_FLAGS = "01";

    public W3cTraceContext {
        traceparent = requireValidTraceparent(traceparent);
        tracestate = tracestate == null ? "" : tracestate.strip();
    }

    public static W3cTraceContext createRoot() {
        return new W3cTraceContext(formatTraceparent(randomHex(16), randomHex(8), DEFAULT_FLAGS), "");
    }

    public static W3cTraceContext fromOrCreate(String traceparent, String tracestate) {
        if (traceparent == null || traceparent.isBlank()) {
            return createRoot().withTracestate(tracestate);
        }
        String normalized = traceparent.strip().toLowerCase(Locale.ROOT);
        if (!TRACEPARENT_PATTERN.matcher(normalized).matches() || isAllZeros(normalized.substring(3, 35))
                || isAllZeros(normalized.substring(36, 52))) {
            return createRoot().withTracestate(tracestate);
        }
        return new W3cTraceContext(normalized, tracestate);
    }

    public W3cTraceContext nextSpan() {
        return new W3cTraceContext(formatTraceparent(traceId(), randomHex(8), traceFlags()), tracestate);
    }

    public W3cTraceContext withTracestate(String nextTracestate) {
        return new W3cTraceContext(traceparent, nextTracestate);
    }

    public String traceId() {
        return traceparent.substring(3, 35);
    }

    public String parentId() {
        return traceparent.substring(36, 52);
    }

    public String traceFlags() {
        return traceparent.substring(53, 55);
    }

    private static String requireValidTraceparent(String traceparent) {
        Objects.requireNonNull(traceparent, "traceparent cannot be null.");
        String normalized = traceparent.strip().toLowerCase(Locale.ROOT);
        if (!TRACEPARENT_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid W3C traceparent.");
        }
        if (isAllZeros(normalized.substring(3, 35)) || isAllZeros(normalized.substring(36, 52))) {
            throw new IllegalArgumentException("W3C traceparent cannot contain all-zero trace or parent id.");
        }
        return normalized;
    }

    private static String formatTraceparent(String traceId, String parentId, String flags) {
        return "00-" + traceId + "-" + parentId + "-" + flags;
    }

    private static String randomHex(int byteCount) {
        byte[] bytes = new byte[byteCount];
        do {
            RANDOM.nextBytes(bytes);
        } while (allZero(bytes));
        return HEX.formatHex(bytes);
    }

    private static boolean allZero(byte[] bytes) {
        for (byte value : bytes) {
            if (value != 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isAllZeros(String value) {
        return value.chars().allMatch(ch -> ch == '0');
    }
}
