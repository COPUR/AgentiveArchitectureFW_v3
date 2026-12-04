package com.xbank.harness.openfinance.adapter.in.web;

import com.xbank.harness.config.SecurityConfig;
import com.xbank.harness.security.CdeVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AccountBalanceController.class, HealthController.class})
@Import({SecurityConfig.class, CdeVerifier.class})
@ActiveProfiles("test")
class AccountBalanceControllerTest {

    private static final String VALID_CERT_SHA256 =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";
    private static final String OTHER_CERT_SHA256 =
            "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsAccountBalanceWhenFapi2HeadersAreValid() throws Exception {
        String accountId = "1b2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d";
        String uri = "http://localhost/api/v1/accounts/" + accountId + "/balance";

        mockMvc.perform(get("/api/v1/accounts/{accountId}/balance", accountId)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("GET", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.account_id").value(accountId))
                .andExpect(jsonPath("$.account_number").value("AE8902300000123456789"))
                .andExpect(jsonPath("$.balance").value(14250.75))
                .andExpect(jsonPath("$.currency").value("AED"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void rejectsBalanceRequestWithoutDpopHeader() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{accountId}/balance", "acc-12345")
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer opaque-token")
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("MISSING_DPOP_PROOF"));
    }

    @Test
    void rejectsBalanceRequestWithMismatchedMtlsTokenBinding() throws Exception {
        String accountId = "acc-12345";
        String uri = "http://localhost/api/v1/accounts/" + accountId + "/balance";

        mockMvc.perform(get("/api/v1/accounts/{accountId}/balance", accountId)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("GET", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, OTHER_CERT_SHA256))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("MTLS_TOKEN_BINDING_MISMATCH"));
    }

    @Test
    void permitsHealthEndpointsWithoutFapi2Headers() throws Exception {
        mockMvc.perform(get("/health/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/health/ready"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void rejectsInvalidAccountIdAndDirectUnverifiedInvocation() throws Exception {
        String badAccountId = "ab";
        String uri = "http://localhost/api/v1/accounts/" + badAccountId + "/balance";

        mockMvc.perform(get("/api/v1/accounts/{accountId}/balance", badAccountId)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("GET", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_ACCOUNT_ID"));

        AccountBalanceController directController = new AccountBalanceController(new CdeVerifier());
        var unauth = directController.getBalance("acc-1234", null, null, null, null);
        org.junit.jupiter.api.Assertions.assertEquals(401, unauth.getStatusCode().value());
    }

    private String buildDpopJwt(String method, String uri) {
        String header = "{\"typ\":\"dpop+jwt\",\"alg\":\"PS256\"}";
        String payload = "{\"htm\":\"" + method + "\",\"htu\":\"" + uri
                + "\",\"jti\":\"" + UUID.randomUUID() + "\",\"iat\":" + Instant.now().getEpochSecond() + "}";
        return b64Url(header) + "." + b64Url(payload) + "." + b64Url("signature");
    }

    private String buildBoundBearerJwt(String certSha256) {
        String header = "{\"typ\":\"at+jwt\",\"alg\":\"PS256\"}";
        String payload = "{\"sub\":\"open-finance-tpp\",\"cnf\":{\"x5t#S256\":\"" + certSha256 + "\"}}";
        return b64Url(header) + "." + b64Url(payload) + "." + b64Url("signature");
    }

    private String b64Url(String raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
