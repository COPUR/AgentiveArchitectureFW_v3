package com.xbank.harness.context.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TrustScoreTest {

    @Test
    public void testTrustScoreMustBeBounded() {
        assertThrows(IllegalArgumentException.class, () -> new TrustScore(-0.01d, "negative"));
        assertThrows(IllegalArgumentException.class, () -> new TrustScore(1.01d, "too high"));
        assertThrows(IllegalArgumentException.class, () -> new TrustScore(Double.NaN, "not a number"));
    }

    @Test
    public void testTrustScoreThresholdComparison() {
        TrustScore sourceTrust = new TrustScore(0.82d, "approved source and recent retrieval");
        TrustScore threshold = new TrustScore(0.70d, "minimum threshold");

        assertTrue(sourceTrust.meets(threshold));
        assertFalse(new TrustScore(0.60d, "unreconciled source").meets(threshold));
    }
}
