package com.xbank.harness.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Verifies FAPI2 / PCI-DSS CDE request invariants:
 * Bearer authorization, DPoP proof JWT (typ, alg, htm, htu, jti replay cache, iat freshness),
 * mTLS X-Client-Cert-SHA256 thumbprint validation/binding, and CDE route isolation.
 */
@Component
public class CdeVerifier {

    public static final String HEADER_AUTHORIZATION = "Authorization";
    public static final String HEADER_DPOP = "DPoP";
    public static final String HEADER_CLIENT_CERT_SHA256 = "X-Client-Cert-SHA256";
    public static final Duration DEFAULT_MAX_CLOCK_SKEW = Duration.ofSeconds(60);

    private static final Pattern HEX_SHA256 = Pattern.compile("^[0-9a-fA-F]{64}$");
    private static final Pattern BASE64URL_SHA256 = Pattern.compile("^[A-Za-z0-9_-]{43}$");

    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Duration maxClockSkew;
    private final Set<String> trustedClientThumbprints;
    private final Map<String, Instant> seenJtiRegistry = new ConcurrentHashMap<>();

    public CdeVerifier() {
        this(Clock.systemUTC(), DEFAULT_MAX_CLOCK_SKEW, Collections.emptySet());
    }

    @Autowired
    public CdeVerifier(
            @Value("${xbank.security.mtls.trusted-thumbprints:}") String trustedThumbprintsCsv) {
        this(Clock.systemUTC(), DEFAULT_MAX_CLOCK_SKEW, parseThumbprintCsv(trustedThumbprintsCsv));
    }

    public CdeVerifier(Clock clock, Duration maxClockSkew, Set<String> trustedClientThumbprints) {
        this.objectMapper = new ObjectMapper();
        this.clock = clock == null ? Clock.systemUTC() : clock;
        this.maxClockSkew = maxClockSkew == null ? DEFAULT_MAX_CLOCK_SKEW : maxClockSkew;
        this.trustedClientThumbprints = trustedClientThumbprints == null
                ? Collections.emptySet()
                : trustedClientThumbprints.stream()
                        .filter(s -> s != null && !s.isBlank())
                        .map(s -> s.trim().toLowerCase(Locale.ROOT))
                        .collect(Collectors.toUnmodifiableSet());
    }

    public record VerificationResult(boolean allowed, int httpStatus, String errorCode, String reason) {
        public static VerificationResult allow() {
            return new VerificationResult(true, 200, "OK", "FAPI2 and CDE verification succeeded");
        }

        public static VerificationResult unauthorized(String errorCode, String reason) {
            return new VerificationResult(false, 401, errorCode, reason);
        }

        public static VerificationResult forbidden(String errorCode, String reason) {
            return new VerificationResult(false, 403, errorCode, reason);
        }
    }

    public boolean isCdeRoute(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        String normalized = extractNormalizedPath(path);
        return normalized.equals("/api/v1/cards")
                || normalized.startsWith("/api/v1/cards/")
                || normalized.equals("/api/v1/cde")
                || normalized.startsWith("/api/v1/cde/");
    }

    public boolean isProtectedOpenFinanceRoute(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        String normalized = extractNormalizedPath(path);
        return isCdeRoute(normalized)
                || normalized.equals("/api/v1/accounts")
                || normalized.startsWith("/api/v1/accounts/");
    }

    public VerificationResult verify(
            String method,
            String requestUri,
            String authorizationHeader,
            String dpopHeader,
            String clientCertSha256) {
        return verify(method, requestUri, authorizationHeader, dpopHeader, clientCertSha256, null);
    }

    public VerificationResult verify(
            String method,
            String requestUri,
            String authorizationHeader,
            String dpopHeader,
            String clientCertSha256,
            String expectedClientCertSha256) {
        if (method == null || method.isBlank() || requestUri == null || requestUri.isBlank()) {
            return VerificationResult.unauthorized("INVALID_REQUEST_CONTEXT", "HTTP method and URI are required.");
        }

        // 1. Verify Authorization: Bearer <token>
        if (authorizationHeader == null || !authorizationHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return VerificationResult.unauthorized("MISSING_BEARER_TOKEN", "Authorization header must use Bearer scheme.");
        }
        String bearerToken = authorizationHeader.substring(7).trim();
        if (bearerToken.isEmpty()) {
            return VerificationResult.unauthorized("EMPTY_BEARER_TOKEN", "Bearer access token must not be blank.");
        }

        // 2. Verify mTLS Client Certificate SHA-256 Thumbprint
        if (clientCertSha256 == null || clientCertSha256.isBlank()) {
            return VerificationResult.unauthorized("MISSING_MTLS_THUMBPRINT", "X-Client-Cert-SHA256 header is required.");
        }
        String normalizedCert = clientCertSha256.trim();
        if (!isValidSha256Thumbprint(normalizedCert)) {
            return VerificationResult.unauthorized(
                    "INVALID_MTLS_THUMBPRINT_FORMAT",
                    "X-Client-Cert-SHA256 must be a 64-char hex or 43-char base64url SHA-256 thumbprint.");
        }

        if (expectedClientCertSha256 != null && !expectedClientCertSha256.isBlank()
                && !expectedClientCertSha256.trim().equalsIgnoreCase(normalizedCert)) {
            return VerificationResult.forbidden(
                    "MTLS_THUMBPRINT_MISMATCH",
                    "Client certificate thumbprint does not match expected mTLS binding.");
        }

        if (!trustedClientThumbprints.isEmpty()
                && !trustedClientThumbprints.contains(normalizedCert.toLowerCase(Locale.ROOT))) {
            return VerificationResult.forbidden(
                    "MTLS_CLIENT_UNTRUSTED",
                    "Client certificate thumbprint is not present in trusted mTLS allowlist.");
        }

        // If the Bearer token is a JWT with cnf.x5t#S256, enforce mTLS certificate-bound token match
        VerificationResult tokenBindingCheck = verifyBearerCnfBinding(bearerToken, normalizedCert);
        if (!tokenBindingCheck.allowed()) {
            return tokenBindingCheck;
        }

        // 3. Verify DPoP JWT proof (RFC 9449 / FAPI2)
        VerificationResult dpopResult = verifyDpopProof(dpopHeader, method, requestUri);
        if (!dpopResult.allowed()) {
            return dpopResult;
        }

        // 4. Enforce CDE route guardrails (disallow unsafe HTTP methods on CDE routes)
        if (isCdeRoute(requestUri) && !"POST".equalsIgnoreCase(method) && !"GET".equalsIgnoreCase(method)) {
            return VerificationResult.forbidden(
                    "CDE_METHOD_FORBIDDEN",
                    "Unsupported HTTP method on PCI-DSS CDE route.");
        }

        return VerificationResult.allow();
    }

    private VerificationResult verifyBearerCnfBinding(String bearerToken, String clientCertSha256) {
        String[] parts = bearerToken.split("\\.");
        if (parts.length != 3) {
            return VerificationResult.allow();
        }
        try {
            JsonNode payload = decodeJsonSegment(parts[1]);
            JsonNode cnf = payload.path("cnf");
            if (cnf.isObject() && cnf.hasNonNull("x5t#S256")) {
                String boundThumbprint = cnf.get("x5t#S256").asText("").trim();
                if (!boundThumbprint.isEmpty() && !boundThumbprint.equalsIgnoreCase(clientCertSha256)) {
                    return VerificationResult.forbidden(
                            "MTLS_TOKEN_BINDING_MISMATCH",
                            "Bearer token cnf.x5t#S256 does not match X-Client-Cert-SHA256 header.");
                }
            }
            return VerificationResult.allow();
        } catch (IllegalArgumentException e) {
            // Opaque bearer tokens containing dots are tolerated if not JWTs
            return VerificationResult.allow();
        }
    }

    private VerificationResult verifyDpopProof(String dpopHeader, String expectedMethod, String requestUri) {
        if (dpopHeader == null || dpopHeader.isBlank()) {
            return VerificationResult.unauthorized("MISSING_DPOP_PROOF", "DPoP proof header is required.");
        }
        String[] parts = dpopHeader.trim().split("\\.");
        if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank() || parts[2].isBlank()) {
            return VerificationResult.unauthorized("MALFORMED_DPOP_JWT", "DPoP header must be a 3-part compact JWS.");
        }

        JsonNode header;
        JsonNode payload;
        try {
            header = decodeJsonSegment(parts[0]);
            payload = decodeJsonSegment(parts[1]);
        } catch (IllegalArgumentException e) {
            return VerificationResult.unauthorized("INVALID_DPOP_ENCODING", "DPoP JWT header/payload must be valid Base64URL JSON.");
        }

        String typ = header.path("typ").asText("");
        if (!"dpop+jwt".equalsIgnoreCase(typ)) {
            return VerificationResult.unauthorized("INVALID_DPOP_TYP", "DPoP header 'typ' must be 'dpop+jwt'.");
        }

        String alg = header.path("alg").asText("");
        if (alg.isBlank() || "none".equalsIgnoreCase(alg)) {
            return VerificationResult.unauthorized("INVALID_DPOP_ALG", "DPoP header 'alg' must be a signed asymmetric algorithm.");
        }

        String htm = payload.path("htm").asText("");
        if (!expectedMethod.equalsIgnoreCase(htm)) {
            return VerificationResult.unauthorized("DPOP_HTM_MISMATCH", "DPoP 'htm' claim does not match HTTP method.");
        }

        String htu = payload.path("htu").asText("");
        if (!matchesRequestUri(htu, requestUri)) {
            return VerificationResult.unauthorized("DPOP_HTU_MISMATCH", "DPoP 'htu' claim does not match request target URI.");
        }

        JsonNode iatNode = payload.get("iat");
        if (iatNode == null || !iatNode.isIntegralNumber()) {
            return VerificationResult.unauthorized("MISSING_DPOP_IAT", "DPoP 'iat' numeric claim is required.");
        }
        Instant now = clock.instant();
        Instant issuedAt = Instant.ofEpochSecond(iatNode.asLong());
        Duration skew = Duration.between(issuedAt, now).abs();
        if (skew.compareTo(maxClockSkew) > 0) {
            return VerificationResult.unauthorized(
                    "DPOP_IAT_OUT_OF_WINDOW",
                    "DPoP 'iat' timestamp is outside allowed freshness window.");
        }

        String jti = payload.path("jti").asText("").trim();
        if (jti.isEmpty()) {
            return VerificationResult.unauthorized("MISSING_DPOP_JTI", "DPoP 'jti' unique token identifier is required.");
        }

        pruneExpiredJtis(now);
        Instant expiry = now.plus(maxClockSkew.multipliedBy(2));
        Instant existing = seenJtiRegistry.putIfAbsent(jti, expiry);
        if (existing != null && existing.isAfter(now)) {
            return VerificationResult.unauthorized("DPOP_REPLAY_DETECTED", "DPoP 'jti' has already been consumed.");
        }

        return VerificationResult.allow();
    }

    private void pruneExpiredJtis(Instant now) {
        seenJtiRegistry.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
    }

    private JsonNode decodeJsonSegment(String base64UrlSegment) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(base64UrlSegment);
            JsonNode node = objectMapper.readTree(new String(decoded, StandardCharsets.UTF_8));
            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException("JWT segment is not a JSON object");
            }
            return node;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JWT JSON segment", e);
        }
    }

    private boolean matchesRequestUri(String htu, String requestUri) {
        if (htu == null || htu.isBlank() || requestUri == null || requestUri.isBlank()) {
            return false;
        }
        String normalizedHtu = stripQueryAndFragment(htu.trim());
        String normalizedReq = stripQueryAndFragment(requestUri.trim());
        if (normalizedHtu.equalsIgnoreCase(normalizedReq)) {
            return true;
        }
        // Allow comparing path when one side is path-only (e.g., servlet path) and the other is a full URL
        boolean htuIsAbsolute = normalizedHtu.contains("://");
        boolean reqIsAbsolute = normalizedReq.contains("://");
        if (htuIsAbsolute && reqIsAbsolute) {
            return false;
        }
        return extractNormalizedPath(normalizedHtu).equals(extractNormalizedPath(normalizedReq));
    }

    private String stripQueryAndFragment(String uri) {
        int q = uri.indexOf('?');
        String withoutQuery = q >= 0 ? uri.substring(0, q) : uri;
        int f = withoutQuery.indexOf('#');
        return f >= 0 ? withoutQuery.substring(0, f) : withoutQuery;
    }

    private String extractNormalizedPath(String rawUri) {
        String stripped = stripQueryAndFragment(rawUri.trim());
        if (stripped.contains("://")) {
            try {
                String path = URI.create(stripped).getPath();
                return path == null ? "" : path;
            } catch (IllegalArgumentException e) {
                return stripped;
            }
        }
        return stripped;
    }

    private boolean isValidSha256Thumbprint(String value) {
        return HEX_SHA256.matcher(value).matches() || BASE64URL_SHA256.matcher(value).matches();
    }

    private static Set<String> parseThumbprintCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return Collections.emptySet();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
