package com.xbank.harness.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiiMaskerFilterTest {

    private static final String SAMPLE_CARD_TOKEN =
            "a6c3827d8fbe84029cbb863f84dfef2a87df84fa38de2847ff847da938e284ef";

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

    @Test
    void masksEmiratesIdCustomerIdAndLabeledCardTokens() {
        PiiMaskerFilter filter = new PiiMaskerFilter();

        String masked = filter.mask("""
                emirates_id=784-1988-1234567-1
                customer_id=CUST-UAE-90812
                card_token=%s
                {"card_token": "%s"}
                """.formatted(SAMPLE_CARD_TOKEN, SAMPLE_CARD_TOKEN));

        assertFalse(masked.contains("784-1988-1234567-1"));
        assertFalse(masked.contains("CUST-UAE-90812"));
        assertFalse(masked.contains(SAMPLE_CARD_TOKEN));
        assertTrue(masked.contains("[MASKED_EMIRATES_ID]"));
        assertTrue(masked.contains("[MASKED_CUSTOMER_ID]"));
        assertTrue(masked.contains("card_token=[MASKED_CARD_TOKEN]"));
        assertTrue(masked.contains("\"card_token\": \"[MASKED_CARD_TOKEN]\""));
    }

    @Test
    void doesNotMaskUnlabeledSixtyFourCharHexDigests() {
        PiiMaskerFilter filter = new PiiMaskerFilter();
        String gitCommitSha = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

        String masked = filter.mask("commit_sha=" + gitCommitSha);

        assertTrue(masked.contains(gitCommitSha));
    }

    @Test
    void returnsEmptyStringForNullOrBlankInput() {
        PiiMaskerFilter filter = new PiiMaskerFilter();

        assertEquals("", filter.mask(null));
        assertEquals("", filter.mask("   "));
    }
}
