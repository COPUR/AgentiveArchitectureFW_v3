package com.xbank.harness.context.application.port.in;

import com.xbank.harness.context.domain.ContextProfile;

public interface EnterpriseContextUseCase {
    ContextProfile assembleContextProfile(AssembleContextProfileCommand command);
}
