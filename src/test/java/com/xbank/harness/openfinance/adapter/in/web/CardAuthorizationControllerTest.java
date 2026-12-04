package com.xbank.harness.openfinance.adapter.in.web;

import com.xbank.harness.config.SecurityConfig;
import com.xbank.harness.security.CdeVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CardAuthorizationController.class)
@Import({SecurityConfig.class, CdeVerifier.class})
@ActiveProfiles("test")
class CardAuthorizationControllerTest {

    private static final String VALID_CERT_SHA256 =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";
    private static final String VALID_CARD_TOKEN =
            "a6c3827d8fbe84029cbb863f84dfef2a87df84fa38de2847ff847da938e284ef";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void approvesTokenizedCardAuthorizationWhenFapi2AndMtlsValid() throws Exception {
        String uri = "http://localhost/api/v1/cards/authorize";
        String body = """
                {
                  "card_token": "%s",
                  "amount": 450.00,
                  "currency": "AED",
                  "merchant_id": "MER-901234",
                  "transaction_id": "TX-40192"
                }
                """.formatted(VALID_CARD_TOKEN);

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("POST", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transaction_id").value("TX-40192"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.auth_code").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void rejectsRawPanInCardTokenFieldWithBadRequest() throws Exception {
        String uri = "http://localhost/api/v1/cards/authorize";
        String body = """
                {
                  "card_token": "4111111111111111",
                  "amount": 450.00,
                  "currency": "AED",
                  "merchant_id": "MER-901234",
                  "transaction_id": "TX-40193"
                }
                """;

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("POST", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_CARD_TOKEN"));
    }

    @Test
    void blocksCardAuthorizationWithoutMtlsCertHeader() throws Exception {
        String uri = "http://localhost/api/v1/cards/authorize";
        String body = """
                {
                  "card_token": "%s",
                  "amount": 100.00,
                  "currency": "AED",
                  "merchant_id": "MER-901234",
                  "transaction_id": "TX-40194"
                }
                """.formatted(VALID_CARD_TOKEN);

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer opaque-token")
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("POST", uri)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("MISSING_MTLS_THUMBPRINT"));
    }

    @Test
    void rejectsReplayedDpopTokenAcrossRequests() throws Exception {
        String uri = "http://localhost/api/v1/cards/authorize";
        String replayedDpop = buildDpopJwt("POST", uri);
        String body = """
                {
                  "card_token": "%s",
                  "amount": 25.00,
                  "currency": "AED",
                  "merchant_id": "MER-901234",
                  "transaction_id": "TX-40195"
                }
                """.formatted(VALID_CARD_TOKEN);

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, replayedDpop)
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, replayedDpop)
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("DPOP_REPLAY_DETECTED"));
    }

    @Test
    void rejectsInvalidAmountCurrencyMerchantAndTransactionFields() throws Exception {
        String uri = "http://localhost/api/v1/cards/authorize";

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"card_token":"%s","amount":0,"currency":"AED","merchant_id":"M1","transaction_id":"TX1"}
                                """.formatted(VALID_CARD_TOKEN))
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("POST", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_AMOUNT"));

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"card_token":"%s","amount":10.0,"currency":"AE","merchant_id":"M1","transaction_id":"TX1"}
                                """.formatted(VALID_CARD_TOKEN))
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("POST", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_CURRENCY"));

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"card_token":"%s","amount":10.0,"currency":"AED","merchant_id":" ","transaction_id":"TX1"}
                                """.formatted(VALID_CARD_TOKEN))
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("POST", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MISSING_MERCHANT_ID"));

        mockMvc.perform(post("/api/v1/cards/authorize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"card_token":"%s","amount":10.0,"currency":"AED","merchant_id":"M1","transaction_id":""}
                                """.formatted(VALID_CARD_TOKEN))
                        .header(CdeVerifier.HEADER_AUTHORIZATION, "Bearer " + buildBoundBearerJwt(VALID_CERT_SHA256))
                        .header(CdeVerifier.HEADER_DPOP, buildDpopJwt("POST", uri))
                        .header(CdeVerifier.HEADER_CLIENT_CERT_SHA256, VALID_CERT_SHA256))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MISSING_TRANSACTION_ID"));

        CardAuthorizationController directController = new CardAuthorizationController(new CdeVerifier());
        var unauth = directController.authorizeCard(null, null, null, null, null);
        org.junit.jupiter.api.Assertions.assertEquals(401, unauth.getStatusCode().value());

        org.springframework.mock.web.MockHttpServletRequest verifiedRequest =
                new org.springframework.mock.web.MockHttpServletRequest();
        verifiedRequest.setAttribute(SecurityConfig.FAPI2_VERIFIED_ATTR, Boolean.TRUE);
        var missingBody = directController.authorizeCard(null, null, null, null, verifiedRequest);
        org.junit.jupiter.api.Assertions.assertEquals(400, missingBody.getStatusCode().value());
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
