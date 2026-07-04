package com.xbank.harness.context.application.port.out;

import com.xbank.harness.context.domain.ContextContract;
import com.xbank.harness.context.domain.ContextPolicyDecision;
import com.xbank.harness.context.domain.ContextRequirement;

import java.time.Instant;

public interface ContextPolicyEvaluationPort {
    ContextPolicyDecision evaluate(ContextRequirement requirement, ContextContract contract, Instant evaluatedAt);
}
