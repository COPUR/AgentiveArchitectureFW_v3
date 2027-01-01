package com.xbank.harness.ingestion.application.port.in;

import com.xbank.harness.ingestion.domain.BianClassificationResult;
import com.xbank.harness.ingestion.domain.Requirement;

public interface IngestionUseCase {

    BianClassificationResult classify(String prdContent);

    Requirement classifyRequirement(String requirementId, String prdContent);

    String ingestAndMap(String prdContent);
}
