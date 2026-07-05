package com.xbank.harness.security;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CdeVerifierTest {

    private static final String CERT_HASH = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test
    void allowsNonCdeRoutesWithoutTokenBindingRequirements() {
        CdeVerifier verifier = new CdeVerifier();

        var result = verifier.verify(new CdeVerifier.CdeRequest(
                "/api/v1/accounts/123/balance",
                null,
                null,
                null,
                Set.of()));

        assertTrue(result.allowed());
    }

    @Test
    void allowsCdeRouteWhenMtlSDpopAndScopeAreValid() {
        CdeVerifier verifier = new CdeVerifier();

        var result = verifier.verify(new CdeVerifier.CdeRequest(
                "/api/v1/cards/authorize",
                CERT_HASH,
                CERT_HASH,
                "proof.jwt",
                Set.of("cde:access")));

        assertTrue(result.allowed());
    }

    @Test
    void deniesCdeRouteWhenBindingsAreMissing() {
        CdeVerifier verifier = new CdeVerifier();

        var result = verifier.verify(new CdeVerifier.CdeRequest(
                "/api/v1/cards/authorize",
                "",
                "",
                "",
                Set.of()));

        assertFalse(result.allowed());
        assertFalse(result.violations().isEmpty());
        assertThrows(SecurityException.class, () -> verifier.requireValid(new CdeVerifier.CdeRequest(
                "/api/v1/cards/authorize",
                "",
                "",
                "",
                Set.of())));
    }
}
