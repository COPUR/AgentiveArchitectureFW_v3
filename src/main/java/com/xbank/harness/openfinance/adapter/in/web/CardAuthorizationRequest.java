package com.xbank.harness.openfinance.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Immutable FAPI2 Card Authorization verification request matching LLD section 1.2.
 * Uses tokenized 64-char hex card_token rather than raw PANs.
 */
public record CardAuthorizationRequest(
        @JsonProperty("card_token") String cardToken,
        @JsonProperty("amount") BigDecimal amount,
        @JsonProperty("currency") String currency,
        @JsonProperty("merchant_id") String merchantId,
        @JsonProperty("transaction_id") String transactionId
) {
}
