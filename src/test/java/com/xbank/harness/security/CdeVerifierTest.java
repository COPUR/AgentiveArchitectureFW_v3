package com.xbank.harness.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CdeVerifierTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-11-29T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    private static final String VALID_CERT_HEX =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";
    private static final String OTHER_CERT_HEX =
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

    @Test
    void acceptsValidFapi2DpopAndMtlsRequest() {
        CdeVerifier verifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of(VALID_CERT_HEX));
        String dpop = buildDpopJwt("dpop+jwt", "PS256", "POST", "https://api.xbank.ae/api/v1/cards/authorize", "jti-001", FIXED_NOW.getEpochSecond());
        String bearer = "Bearer " + buildBearerJwtWithCnf(VALID_CERT_HEX);

        CdeVerifier.VerificationResult result = verifier.verify(
                "POST",
                "https://api.xbank.ae/api/v1/cards/authorize",
                bearer,
                dpop,
                VALID_CERT_HEX);

        assertTrue(result.allowed());
        assertEquals(200, result.httpStatus());
    }

    @Test
    void rejectsMissingOrNonBearerAuthorizationHeader() {
        CdeVerifier verifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of());
        String dpop = buildDpopJwt("dpop+jwt", "ES256", "GET", "/api/v1/accounts/acc-1/balance", "jti-002", FIXED_NOW.getEpochSecond());

        CdeVerifier.VerificationResult missing = verifier.verify("GET", "/api/v1/accounts/acc-1/balance", null, dpop, VALID_CERT_HEX);
        CdeVerifier.VerificationResult basic = verifier.verify("GET", "/api/v1/accounts/acc-1/balance", "Basic abc", dpop, VALID_CERT_HEX);

        assertFalse(missing.allowed());
        assertEquals(401, missing.httpStatus());
        assertEquals("MISSING_BEARER_TOKEN", missing.errorCode());
        assertFalse(basic.allowed());
        assertEquals(401, basic.httpStatus());
    }

    @Test
    void rejectsInvalidDpopTypAndUnsignedAlg() {
        CdeVerifier verifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of());
        String wrongTyp = buildDpopJwt("JWT", "PS256", "GET", "/api/v1/accounts/acc-1/balance", "jti-003", FIXED_NOW.getEpochSecond());
        String noneAlg = buildDpopJwt("dpop+jwt", "none", "GET", "/api/v1/accounts/acc-1/balance", "jti-004", FIXED_NOW.getEpochSecond());

        CdeVerifier.VerificationResult typRes = verifier.verify("GET", "/api/v1/accounts/acc-1/balance", "Bearer token-1", wrongTyp, VALID_CERT_HEX);
        CdeVerifier.VerificationResult algRes = verifier.verify("GET", "/api/v1/accounts/acc-1/balance", "Bearer token-1", noneAlg, VALID_CERT_HEX);

        assertFalse(typRes.allowed());
        assertEquals("INVALID_DPOP_TYP", typRes.errorCode());
        assertFalse(algRes.allowed());
        assertEquals("INVALID_DPOP_ALG", algRes.errorCode());
    }

    @Test
    void rejectsDpopHtmAndHtuMismatches() {
        CdeVerifier verifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of());
        String wrongMethod = buildDpopJwt("dpop+jwt", "PS256", "GET", "/api/v1/cards/authorize", "jti-005", FIXED_NOW.getEpochSecond());
        String wrongUri = buildDpopJwt("dpop+jwt", "PS256", "POST", "/api/v1/accounts/123/balance", "jti-006", FIXED_NOW.getEpochSecond());

        CdeVerifier.VerificationResult methodRes = verifier.verify("POST", "/api/v1/cards/authorize", "Bearer token-1", wrongMethod, VALID_CERT_HEX);
        CdeVerifier.VerificationResult uriRes = verifier.verify("POST", "/api/v1/cards/authorize", "Bearer token-1", wrongUri, VALID_CERT_HEX);

        assertFalse(methodRes.allowed());
        assertEquals("DPOP_HTM_MISMATCH", methodRes.errorCode());
        assertFalse(uriRes.allowed());
        assertEquals("DPOP_HTU_MISMATCH", uriRes.errorCode());
    }

    @Test
    void rejectsStaleDpopIatAndReplayedJti() {
        CdeVerifier verifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of());
        String stale = buildDpopJwt("dpop+jwt", "PS256", "POST", "/api/v1/cards/authorize", "jti-stale", FIXED_NOW.minusSeconds(120).getEpochSecond());
        String fresh = buildDpopJwt("dpop+jwt", "PS256", "POST", "/api/v1/cards/authorize", "jti-replay-1", FIXED_NOW.getEpochSecond());

        CdeVerifier.VerificationResult staleRes = verifier.verify("POST", "/api/v1/cards/authorize", "Bearer token-1", stale, VALID_CERT_HEX);
        CdeVerifier.VerificationResult firstUse = verifier.verify("POST", "/api/v1/cards/authorize", "Bearer token-1", fresh, VALID_CERT_HEX);
        CdeVerifier.VerificationResult replayUse = verifier.verify("POST", "/api/v1/cards/authorize", "Bearer token-1", fresh, VALID_CERT_HEX);

        assertFalse(staleRes.allowed());
        assertEquals("DPOP_IAT_OUT_OF_WINDOW", staleRes.errorCode());
        assertTrue(firstUse.allowed());
        assertFalse(replayUse.allowed());
        assertEquals(401, replayUse.httpStatus());
        assertEquals("DPOP_REPLAY_DETECTED", replayUse.errorCode());
    }

    @Test
    void rejectsMissingOrMismatchedMtlsThumbprintAndTokenBinding() {
        CdeVerifier verifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of(VALID_CERT_HEX));
        String dpop1 = buildDpopJwt("dpop+jwt", "PS256", "POST", "/api/v1/cards/authorize", "jti-mtls-1", FIXED_NOW.getEpochSecond());
        String dpop2 = buildDpopJwt("dpop+jwt", "PS256", "POST", "/api/v1/cards/authorize", "jti-mtls-2", FIXED_NOW.getEpochSecond());
        String dpop3 = buildDpopJwt("dpop+jwt", "PS256", "POST", "/api/v1/cards/authorize", "jti-mtls-3", FIXED_NOW.getEpochSecond());

        CdeVerifier.VerificationResult missing = verifier.verify("POST", "/api/v1/cards/authorize", "Bearer token-1", dpop1, null);
        CdeVerifier.VerificationResult untrusted = verifier.verify("POST", "/api/v1/cards/authorize", "Bearer token-1", dpop2, OTHER_CERT_HEX);
        CdeVerifier.VerificationResult boundMismatch = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of())
                .verify("POST", "/api/v1/cards/authorize", "Bearer " + buildBearerJwtWithCnf(VALID_CERT_HEX), dpop3, OTHER_CERT_HEX);

        assertFalse(missing.allowed());
        assertEquals(401, missing.httpStatus());
        assertFalse(untrusted.allowed());
        assertEquals(403, untrusted.httpStatus());
        assertEquals("MTLS_CLIENT_UNTRUSTED", untrusted.errorCode());
        assertFalse(boundMismatch.allowed());
        assertEquals(403, boundMismatch.httpStatus());
        assertEquals("MTLS_TOKEN_BINDING_MISMATCH", boundMismatch.errorCode());
    }

    @Test
    void identifiesCdeAndOpenFinanceProtectedRoutesAndBlocksUnsupportedCdeMethods() {
        CdeVerifier verifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), Set.of());
        String deleteDpop = buildDpopJwt("dpop+jwt", "PS256", "DELETE", "/api/v1/cards/authorize", "jti-del-1", FIXED_NOW.getEpochSecond());

        assertTrue(verifier.isCdeRoute("/api/v1/cards/authorize"));
        assertTrue(verifier.isCdeRoute("/api/v1/cde/vault"));
        assertFalse(verifier.isCdeRoute("/api/v1/accounts/123/balance"));
        assertTrue(verifier.isProtectedOpenFinanceRoute("/api/v1/accounts/123/balance"));
        assertFalse(verifier.isProtectedOpenFinanceRoute("/health/live"));

        CdeVerifier.VerificationResult deleteRes = verifier.verify(
                "DELETE", "/api/v1/cards/authorize", "Bearer token-1", deleteDpop, VALID_CERT_HEX);
        assertFalse(deleteRes.allowed());
        assertEquals(403, deleteRes.httpStatus());
        assertEquals("CDE_METHOD_FORBIDDEN", deleteRes.errorCode());
    }

    @Test
    void coversRouteNullsConstructorsThumbprintFormatsAndDpopValidationEdgeCases() {
        CdeVerifier defaultVerifier = new CdeVerifier();
        CdeVerifier csvVerifier = new CdeVerifier(VALID_CERT_HEX + " , " + OTHER_CERT_HEX);
        assertFalse(defaultVerifier.isCdeRoute(null));
        assertFalse(defaultVerifier.isCdeRoute("  "));
        assertTrue(defaultVerifier.isCdeRoute("/api/v1/cards"));
        assertTrue(defaultVerifier.isCdeRoute("/api/v1/cde"));
        assertFalse(defaultVerifier.isProtectedOpenFinanceRoute(null));
        assertTrue(defaultVerifier.isProtectedOpenFinanceRoute("/api/v1/accounts"));

        // Invalid request context & empty bearer
        assertEquals("INVALID_REQUEST_CONTEXT",
                defaultVerifier.verify("", "/api/v1/accounts", "Bearer tok", "a.b.c", VALID_CERT_HEX).errorCode());
        assertEquals("EMPTY_BEARER_TOKEN",
                defaultVerifier.verify("GET", "/api/v1/accounts", "Bearer   ", "a.b.c", VALID_CERT_HEX).errorCode());

        // Invalid mTLS format and explicit binding mismatch
        assertEquals("INVALID_MTLS_THUMBPRINT_FORMAT",
                defaultVerifier.verify("GET", "/api/v1/accounts", "Bearer tok", "a.b.c", "short-cert").errorCode());
        assertEquals("MTLS_THUMBPRINT_MISMATCH",
                csvVerifier.verify("GET", "/api/v1/accounts", "Bearer tok", "a.b.c", VALID_CERT_HEX, OTHER_CERT_HEX).errorCode());

        // Malformed / invalid encoding / missing iat & jti DPoP proofs
        assertEquals("MALFORMED_DPOP_JWT",
                defaultVerifier.verify("GET", "/api/v1/accounts", "Bearer tok", "only.two", VALID_CERT_HEX).errorCode());
        assertEquals("INVALID_DPOP_ENCODING",
                defaultVerifier.verify("GET", "/api/v1/accounts", "Bearer tok", "!!!.???.sig", VALID_CERT_HEX).errorCode());

        String noIat = base64Url("{\"typ\":\"dpop+jwt\",\"alg\":\"PS256\"}") + "."
                + base64Url("{\"htm\":\"GET\",\"htu\":\"/api/v1/accounts\",\"jti\":\"j1\"}") + "." + base64Url("sig");
        assertEquals("MISSING_DPOP_IAT",
                defaultVerifier.verify("GET", "/api/v1/accounts", "Bearer tok", noIat, VALID_CERT_HEX).errorCode());

        String noJti = buildDpopJwt("dpop+jwt", "PS256", "GET", "/api/v1/accounts", "", Instant.now().getEpochSecond());
        assertEquals("MISSING_DPOP_JTI",
                defaultVerifier.verify("GET", "/api/v1/accounts", "Bearer tok", noJti, VALID_CERT_HEX).errorCode());

        // Base64URL 43-char thumbprint + opaque dotted bearer + query/fragment normalization + absolute URL mismatch
        String base64UrlThumbprint = "n4bQgYhMfWWaL-qgxVrQFaO_TxsrC4Is0V1sFbDwCgg";
        CdeVerifier fixedVerifier = new CdeVerifier(FIXED_CLOCK, Duration.ofSeconds(60), null);
        String okDpop = buildDpopJwt("dpop+jwt", "PS256", "GET",
                "https://api.xbank.ae/api/v1/accounts/123/balance?foo=1#frag", "jti-b64-1", FIXED_NOW.getEpochSecond());
        assertTrue(fixedVerifier.verify("GET", "/api/v1/accounts/123/balance?bar=2",
                "Bearer not.a.jwt", okDpop, base64UrlThumbprint, base64UrlThumbprint).allowed());

        String mismatchAbsDpop = buildDpopJwt("dpop+jwt", "PS256", "GET",
                "https://other.xbank.ae/api/v1/accounts/123/balance", "jti-abs-2", FIXED_NOW.getEpochSecond());
        assertEquals("DPOP_HTU_MISMATCH",
                fixedVerifier.verify("GET", "https://api.xbank.ae/api/v1/accounts/123/balance",
                        "Bearer tok", mismatchAbsDpop, base64UrlThumbprint).errorCode());
    }

    private String buildDpopJwt(String typ, String alg, String htm, String htu, String jti, long iat) {
        String headerJson = "{\"typ\":\"" + typ + "\",\"alg\":\"" + alg + "\"}";
        String payloadJson = "{\"htm\":\"" + htm + "\",\"htu\":\"" + htu + "\",\"jti\":\"" + jti + "\",\"iat\":" + iat + "}";
        return base64Url(headerJson) + "." + base64Url(payloadJson) + "." + base64Url("sig-bytes");
    }

    private String buildBearerJwtWithCnf(String x5tS256) {
        String headerJson = "{\"typ\":\"at+jwt\",\"alg\":\"PS256\"}";
        String payloadJson = "{\"sub\":\"tpp-client-1\",\"cnf\":{\"x5t#S256\":\"" + x5tS256 + "\"}}";
        return base64Url(headerJson) + "." + base64Url(payloadJson) + "." + base64Url("sig-bytes");
    }

    private String base64Url(String raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
