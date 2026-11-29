package com.xbank.harness.openfinance.adapter.in.web;

import com.xbank.harness.config.SecurityConfig;
import com.xbank.harness.security.CdeVerifier;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Open Finance FAPI2 Account Balance Inquiry REST controller (LLD section 1.1).
 */
@RestController
@RequestMapping("/api/v1/accounts")
public class AccountBalanceController {

    private static final Pattern SAFE_ACCOUNT_ID = Pattern.compile("^[A-Za-z0-9-]{4,64}$");

    private final CdeVerifier cdeVerifier;

    public AccountBalanceController(CdeVerifier cdeVerifier) {
        this.cdeVerifier = cdeVerifier;
    }

    @GetMapping("/{accountId}/balance")
    public ResponseEntity<?> getBalance(
            @PathVariable("accountId") String accountId,
            @RequestHeader(value = CdeVerifier.HEADER_AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = CdeVerifier.HEADER_DPOP, required = false) String dpop,
            @RequestHeader(value = CdeVerifier.HEADER_CLIENT_CERT_SHA256, required = false) String clientCertSha256,
            HttpServletRequest request) {
        if (request == null || !Boolean.TRUE.equals(request.getAttribute(SecurityConfig.FAPI2_VERIFIED_ATTR))) {
            String requestUri = request != null && request.getRequestURL() != null
                    ? request.getRequestURL().toString()
                    : "/api/v1/accounts/" + accountId + "/balance";
            CdeVerifier.VerificationResult verification = cdeVerifier.verify(
                    "GET", requestUri, authorization, dpop, clientCertSha256);
            if (!verification.allowed()) {
                return ResponseEntity.status(verification.httpStatus())
                        .body(Map.of("error", verification.errorCode(), "message", verification.reason()));
            }
        }

        if (accountId == null || !SAFE_ACCOUNT_ID.matcher(accountId.trim()).matches()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "INVALID_ACCOUNT_ID", "message", "Account identifier format is invalid."));
        }

        AccountBalanceResponse response = new AccountBalanceResponse(
                accountId.trim(),
                "AE8902300000123456789",
                new BigDecimal("14250.75"),
                "AED",
                "ACTIVE",
                Instant.now());
        return ResponseEntity.ok(response);
    }
}
