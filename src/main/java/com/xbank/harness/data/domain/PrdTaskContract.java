package com.xbank.harness.data.domain;

import java.util.List;

/**
 * Typed Product Requirements Document (PRD) task contract consumed by orchestration and domain services.
 */
public record PrdTaskContract(
        String taskId,
        String agentId,
        String taskType,
        String summary,
        BianServiceDomain bianDomain,
        List<String> acceptanceCriteria,
        String priority
) {
    public PrdTaskContract {
        acceptanceCriteria = acceptanceCriteria == null ? List.of() : List.copyOf(acceptanceCriteria);
    }
}
