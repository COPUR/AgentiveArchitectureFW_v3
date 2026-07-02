package com.xbank.harness.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiiMaskerFilterTest {

    @Test
    void masksCommonSensitiveValues() {
        PiiMaskerFilter filter = new PiiMaskerFilter();

        String masked = filter.mask("""
                customer=ali@example.com
                mobile=+971501234567
                iban=AE070331234567890123456
                pan=4111 1111 1111 1111
                """);

        assertFalse(masked.contains("ali@example.com"));
        assertFalse(masked.contains("+971501234567"));
        assertFalse(masked.contains("AE070331234567890123456"));
        assertFalse(masked.contains("4111 1111 1111 1111"));
        assertTrue(masked.contains("[MASKED_EMAIL]"));
        assertTrue(masked.contains("[MASKED_PHONE]"));
        assertTrue(masked.contains("[MASKED_IBAN]"));
        assertTrue(masked.contains("[MASKED_PAN:1111]"));
    }
}
