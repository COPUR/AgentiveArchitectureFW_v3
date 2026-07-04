package com.xbank.harness.context.application.port.out;

import com.xbank.harness.context.domain.ContextRequirement;

public interface ContextRequirementStorePort {
    void save(ContextRequirement requirement);
}
