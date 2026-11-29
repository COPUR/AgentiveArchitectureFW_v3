package com.xbank.harness.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogSanitizerTest {

    private static final String SAMPLE_CARD_TOKEN =
            "a6c3827d8fbe84029cbb863f84dfef2a87df84fa38de2847ff847da938e284ef";

    @Test
    void sanitizesAllPiiAndChdFieldsFromLogPayloads() {
        LogSanitizer sanitizer = new LogSanitizer(new PiiMaskerFilter());

        String sanitized = sanitizer.sanitize(
                "user=ops@xbank.ae phone=+971551234567 eid=784-1990-7654321-3 "
                        + "cust=CUST-44910 iban=AE890230000012345678901 "
                        + "card_token=" + SAMPLE_CARD_TOKEN + " pan=4532-1234-5678-9012");

        assertFalse(sanitized.contains("ops@xbank.ae"));
        assertFalse(sanitized.contains("+971551234567"));
        assertFalse(sanitized.contains("784-1990-7654321-3"));
        assertFalse(sanitized.contains("CUST-44910"));
        assertFalse(sanitized.contains("AE890230000012345678901"));
        assertFalse(sanitized.contains(SAMPLE_CARD_TOKEN));
        assertFalse(sanitized.contains("4532-1234-5678-9012"));
        assertTrue(sanitized.contains("[MASKED_EMAIL]"));
        assertTrue(sanitized.contains("[MASKED_PHONE]"));
        assertTrue(sanitized.contains("[MASKED_EMIRATES_ID]"));
        assertTrue(sanitized.contains("[MASKED_CUSTOMER_ID]"));
        assertTrue(sanitized.contains("[MASKED_IBAN]"));
        assertTrue(sanitized.contains("[MASKED_CARD_TOKEN]"));
        assertTrue(sanitized.contains("[MASKED_PAN:9012]"));
    }

    @Test
    void neutralizesCrlfLogInjectionInSingleLineMode() {
        LogSanitizer sanitizer = new LogSanitizer(new PiiMaskerFilter());

        String safeLine = sanitizer.sanitizeSingleLine("Auth ok for CUST-1001\r\nFAKE_AUDIT_ENTRY=true");

        assertFalse(safeLine.contains("\r"));
        assertFalse(safeLine.contains("\n"));
        assertFalse(safeLine.contains("CUST-1001"));
        assertTrue(safeLine.contains("[MASKED_CUSTOMER_ID]"));
        assertEquals("Auth ok for [MASKED_CUSTOMER_ID] FAKE_AUDIT_ENTRY=true", safeLine);
    }
}
