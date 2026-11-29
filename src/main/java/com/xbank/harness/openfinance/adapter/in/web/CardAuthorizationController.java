package com.xbank.harness.openfinance.adapter.in.web;

import com.xbank.harness.config.SecurityConfig;
import com.xbank.harness.security.CdeVerifier;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Open Finance FAPI2 / PCI-DSS CDE Card Authorization REST controller (LLD section 1.2).
 * Rejects raw PANs and requires tokenized 64-char SHA-256 card tokens.
 */
@RestController
@RequestMapping("/api/v1/cards")
public class CardAuthorizationController {

    private static final Pattern CARD_TOKEN_HEX_64 = Pattern.compile("^[0-9a-fA-F]{64}$");
    private static final Pattern ISO_CURRENCY = Pattern.compile("^[A-Z]{3}$");

    private final CdeVerifier cdeVerifier;

    public CardAuthorizationController(CdeVerifier cdeVerifier) {
        this.cdeVerifier = cdeVerifier;
    }

    @PostMapping("/authorize")
    public ResponseEntity<?> authorizeCard(
            @RequestBody CardAuthorizationRequest payload,
            @RequestHeader(value = CdeVerifier.HEADER_AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = CdeVerifier.HEADER_DPOP, required = false) String dpop,
            @RequestHeader(value = CdeVerifier.HEADER_CLIENT_CERT_SHA256, required = false) String clientCertSha256,
            HttpServletRequest request) {
        if (request == null || !Boolean.TRUE.equals(request.getAttribute(SecurityConfig.FAPI2_VERIFIED_ATTR))) {
            String requestUri = request != null && request.getRequestURL() != null
                    ? request.getRequestURL().toString()
                    : "/api/v1/cards/authorize";
            CdeVerifier.VerificationResult verification = cdeVerifier.verify(
                    "POST", requestUri, authorization, dpop, clientCertSha256);
            if (!verification.allowed()) {
                return ResponseEntity.status(verification.httpStatus())
                        .body(Map.of("error", verification.errorCode(), "message", verification.reason()));
            }
        }

        if (payload == null) {
            return badRequest("MISSING_PAYLOAD", "Authorization request body is required.");
        }
        if (payload.cardToken() == null || !CARD_TOKEN_HEX_64.matcher(payload.cardToken().trim()).matches()) {
            return badRequest("INVALID_CARD_TOKEN", "card_token must be a tokenized 64-character hex SHA-256 value (raw PANs are prohibited).");
        }
        if (payload.amount() == null || payload.amount().compareTo(BigDecimal.ZERO) <= 0) {
            return badRequest("INVALID_AMOUNT", "amount must be strictly positive.");
        }
        if (payload.currency() == null || !ISO_CURRENCY.matcher(payload.currency().trim().toUpperCase(Locale.ROOT)).matches()) {
            return badRequest("INVALID_CURRENCY", "currency must be a 3-letter ISO-4217 code.");
        }
        if (payload.merchantId() == null || payload.merchantId().isBlank()) {
            return badRequest("MISSING_MERCHANT_ID", "merchant_id is required.");
        }
        if (payload.transactionId() == null || payload.transactionId().isBlank()) {
            return badRequest("MISSING_TRANSACTION_ID", "transaction_id is required.");
        }

        String authCode = "AUTH-" + String.format("%06d", Math.abs(payload.transactionId().hashCode()) % 1_000_000);
        CardAuthorizationResponse response = new CardAuthorizationResponse(
                payload.transactionId().trim(),
                "APPROVED",
                authCode,
                Instant.now());
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<Map<String, String>> badRequest(String code, String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", code, "message", message));
    }
}
