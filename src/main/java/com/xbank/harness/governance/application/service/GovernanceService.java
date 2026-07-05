package com.xbank.harness.governance.application.service;

import com.xbank.harness.governance.application.port.in.GovernanceUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class GovernanceService implements GovernanceUseCase {
    private static final Logger LOGGER = LoggerFactory.getLogger(GovernanceService.class);

    @Override
    public void notifyCabBoard(String complianceResult) {
        if (complianceResult == null) {
            throw new IllegalArgumentException("Cannot notify board with null compliance result.");
        }
        LOGGER.info("Notifying CAB Board with result={}", complianceResult);
    }
}
