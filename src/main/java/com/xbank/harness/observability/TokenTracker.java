package com.xbank.harness.observability;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class TokenTracker {
    private static final Logger LOGGER = LoggerFactory.getLogger(TokenTracker.class);

    private final AtomicInteger totalTokensConsumed = new AtomicInteger(0);

    public void trackTokens(String operation, int estimatedTokens) {
        int currentTotal = totalTokensConsumed.addAndGet(estimatedTokens);
        LOGGER.info("TOKEN_METRIC operation={} estimatedTokens={} totalSessionUsage={}",
                operation,
                estimatedTokens,
                currentTotal);
    }
}
