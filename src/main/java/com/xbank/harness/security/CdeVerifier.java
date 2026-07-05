package com.xbank.harness.security;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class CdeVerifier {

    private static final Pattern SHA_256_HEX = Pattern.compile("^[A-Fa-f0-9]{64}$");
    private static final String REQUIRED_CDE_SCOPE = "cde:access";

    public CdeVerificationResult verify(CdeRequest request) {
        if (request == null) {
            return CdeVerificationResult.deny(List.of("CDE request is missing."));
        }

        if (!isCdeRoute(request.route())) {
            return CdeVerificationResult.allow();
        }

        List<String> violations = new ArrayList<>();
        if (!isValidSha256(request.mtlsCertificateSha256())) {
            violations.add("mTLS certificate SHA-256 hash is missing or invalid.");
        }
        if (!isValidSha256(request.tokenBoundCertificateSha256())) {
            violations.add("Token-bound certificate SHA-256 hash is missing or invalid.");
        }
        if (isValidSha256(request.mtlsCertificateSha256())
                && isValidSha256(request.tokenBoundCertificateSha256())
                && !request.mtlsCertificateSha256().equalsIgnoreCase(request.tokenBoundCertificateSha256())) {
            violations.add("mTLS certificate hash does not match the token binding.");
        }
        if (request.dpopProofJws() == null || request.dpopProofJws().isBlank()) {
            violations.add("DPoP proof is required for CDE routes.");
        }
        if (request.scopes() == null || !request.scopes().contains(REQUIRED_CDE_SCOPE)) {
            violations.add("Required scope cde:access is missing.");
        }

        if (violations.isEmpty()) {
            return CdeVerificationResult.allow();
        }
        return CdeVerificationResult.deny(violations);
    }

    public void requireValid(CdeRequest request) {
        CdeVerificationResult result = verify(request);
        if (!result.allowed()) {
            throw new SecurityException("CDE verification failed: " + String.join(" ", result.violations()));
        }
    }

    private boolean isCdeRoute(String route) {
        if (route == null || route.isBlank()) {
            return false;
        }
        return route.startsWith("/api/v1/cards/authorize") || route.startsWith("/cde/");
    }

    private boolean isValidSha256(String value) {
        return value != null && SHA_256_HEX.matcher(value).matches();
    }

    public record CdeRequest(
            String route,
            String mtlsCertificateSha256,
            String tokenBoundCertificateSha256,
            String dpopProofJws,
            Set<String> scopes) {
    }

    public record CdeVerificationResult(boolean allowed, List<String> violations) {
        static CdeVerificationResult allow() {
            return new CdeVerificationResult(true, List.of());
        }

        static CdeVerificationResult deny(List<String> violations) {
            return new CdeVerificationResult(false, List.copyOf(violations));
        }
    }
}
