package com.xbank.harness.ingestion.application.service;

import com.xbank.harness.ingestion.application.port.in.IngestionUseCase;
import com.xbank.harness.ingestion.domain.BianClassificationResult;
import com.xbank.harness.ingestion.domain.IngestionBianDomain;
import com.xbank.harness.ingestion.domain.Requirement;
import org.springframework.stereotype.Service;

/**
 * Hexagonal application service classifying inbound PRD requirements into typed BIAN Service
 * Domains via {@link IngestionBianDomain} token-boundary rules (EAF-US-007 / XBF-9).
 */
@Service
public class IngestionService implements IngestionUseCase {

    @Override
    public BianClassificationResult classify(String prdContent) {
        return IngestionBianDomain.classify(prdContent);
    }

    @Override
    public Requirement classifyRequirement(String requirementId, String prdContent) {
        if (requirementId == null || requirementId.isBlank()) {
            throw new IllegalArgumentException("COMPLIANCE VIOLATION: requirementId cannot be empty.");
        }
        BianClassificationResult result = classify(prdContent);
        Requirement requirement = new Requirement(requirementId.trim(), prdContent);
        requirement.applyClassification(result);
        return requirement;
    }

    @Override
    public String ingestAndMap(String prdContent) {
        return classify(prdContent).toLegacyBanner();
    }
}
