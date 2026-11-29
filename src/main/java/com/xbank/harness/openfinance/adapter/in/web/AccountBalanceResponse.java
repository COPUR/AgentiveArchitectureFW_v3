package com.xbank.harness.openfinance.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Immutable FAPI2 Account Balance inquiry response matching LLD section 1.1.
 */
public record AccountBalanceResponse(
        @JsonProperty("account_id") String accountId,
        @JsonProperty("account_number") String accountNumber,
        @JsonProperty("balance") BigDecimal balance,
        @JsonProperty("currency") String currency,
        @JsonProperty("status") String status,
        @JsonProperty("timestamp") Instant timestamp
) {
}
