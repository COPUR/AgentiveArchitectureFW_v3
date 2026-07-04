package com.xbank.harness.context.application.port.out;

import com.xbank.harness.context.domain.ContextRequirement;

import java.util.List;

public interface ContextRequirementLoadPort {
    List<ContextRequirement> loadByBusinessIntent(String businessIntent);
}
