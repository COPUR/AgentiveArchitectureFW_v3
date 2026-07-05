package com.xbank.harness.observability;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TraceLogger {
    private static final Logger LOGGER = LoggerFactory.getLogger(TraceLogger.class);
    
    public void logTrace(String context, String message) {
        LOGGER.info("TRACE context={} message={}", context, message);
    }
}
