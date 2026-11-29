package com.xbank.harness.openfinance.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/**
 * Immutable FAPI2 Card Authorization verification response matching LLD section 1.2.
 */
public record CardAuthorizationResponse(
        @JsonProperty("transaction_id") String transactionId,
        @JsonProperty("status") String status,
        @JsonProperty("auth_code") String authCode,
        @JsonProperty("timestamp") Instant timestamp
) {
}
