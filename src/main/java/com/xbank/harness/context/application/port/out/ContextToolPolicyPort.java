package com.xbank.harness.context.application.port.out;

public interface ContextToolPolicyPort {
    ContextToolPolicyResult checkToolCall(ContextToolPolicyRequest request);
}
