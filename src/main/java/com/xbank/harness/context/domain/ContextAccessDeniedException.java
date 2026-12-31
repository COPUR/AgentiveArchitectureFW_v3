package com.xbank.harness.context.domain;

public class ContextAccessDeniedException extends RuntimeException {

    private final String reasonCode;

    public ContextAccessDeniedException(String reasonCode, String message) {
        super(message);
        if (reasonCode == null || reasonCode.isBlank()) {
            throw new IllegalArgumentException("Reason code cannot be blank.");
        }
        this.reasonCode = reasonCode;
    }

    public String reasonCode() {
        return reasonCode;
    }
}
