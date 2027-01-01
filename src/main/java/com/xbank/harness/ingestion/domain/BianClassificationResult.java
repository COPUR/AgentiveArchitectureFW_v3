package com.xbank.harness.ingestion.domain;

import com.xbank.harness.data.domain.BianMappingContract;
import com.xbank.harness.data.domain.BianServiceDomain;

/**
 * Immutable typed BIAN Service Domain classification result produced by {@link IngestionBianDomain}
 * (EAF-US-007 / XBF-9).
 */
public record BianClassificationResult(
        IngestionBianDomain domain,
        BianServiceDomain alignedDataDomain,
        String canonicalDomainName,
        String controlRecord,
        String boundedContext,
        boolean cdeScoped,
        String matchedIndicator
) {

    public BianClassificationResult {
        if (domain == null) {
            throw new IllegalArgumentException("domain must not be null.");
        }
        if (alignedDataDomain == null) {
            throw new IllegalArgumentException("alignedDataDomain must not be null.");
        }
        if (canonicalDomainName == null || canonicalDomainName.isBlank()) {
            throw new IllegalArgumentException("canonicalDomainName must not be blank.");
        }
        if (controlRecord == null || controlRecord.isBlank()) {
            throw new IllegalArgumentException("controlRecord must not be blank.");
        }
        if (boundedContext == null || boundedContext.isBlank()) {
            throw new IllegalArgumentException("boundedContext must not be blank.");
        }
        if (matchedIndicator == null || matchedIndicator.isBlank()) {
            throw new IllegalArgumentException("matchedIndicator must not be blank.");
        }
        canonicalDomainName = canonicalDomainName.trim();
        controlRecord = controlRecord.trim();
        boundedContext = boundedContext.trim();
        matchedIndicator = matchedIndicator.trim();
    }

    public String toLegacyBanner() {
        return "MAPPED_BIAN_DOMAIN: " + canonicalDomainName;
    }

    public BianMappingContract toBianMappingContract(String requirementId) {
        if (requirementId == null || requirementId.isBlank()) {
            throw new IllegalArgumentException("requirementId must not be blank.");
        }
        return new BianMappingContract(
                requirementId.trim(),
                alignedDataDomain,
                controlRecord,
                boundedContext,
                cdeScoped
        );
    }
}
