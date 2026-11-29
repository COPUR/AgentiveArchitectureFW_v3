package com.xbank.harness.security;

import org.springframework.stereotype.Component;

@Component
public class LogSanitizer {

    private final PiiMaskerFilter piiMaskerFilter;

    public LogSanitizer(PiiMaskerFilter piiMaskerFilter) {
        this.piiMaskerFilter = piiMaskerFilter;
    }

    public String sanitize(String message) {
        return piiMaskerFilter.mask(message);
    }

    public String sanitizeSingleLine(String message) {
        String masked = piiMaskerFilter.mask(message);
        return masked.replaceAll("[\\r\\n]+", " ").trim();
    }
}
