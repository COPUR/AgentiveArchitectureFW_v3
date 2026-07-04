package com.xbank.harness.context.application.service;

import com.xbank.harness.context.application.port.out.ContextToolPolicyPort;
import com.xbank.harness.context.application.port.out.ContextToolPolicyRequest;
import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnMissingBean(ContextToolPolicyPort.class)
public class AllowAllContextToolPolicyPort implements ContextToolPolicyPort {

    @Override
    public ContextToolPolicyResult checkToolCall(ContextToolPolicyRequest request) {
        return ContextToolPolicyResult.allowed(
                request.getContextProfileId(),
                "No ECA tool policy adapter is configured; request allowed by compatibility adapter.",
                List.of());
    }
}
