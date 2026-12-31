package com.xbank.harness.context.application.port.out;

import com.xbank.harness.context.domain.ContextProfile;

public interface ContextRuntimeGatePort {

    void enforceBeforeHarnessExecution(ContextProfile profile, String consumerAgentId);

    void enforceToolCallAllowed(ContextProfile profile, String consumerAgentId, String toolName);
}
