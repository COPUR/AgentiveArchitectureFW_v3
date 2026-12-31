package com.xbank.harness.data.domain;

/**
 * Typed BIAN Service Domain mapping contract binding a requirement to its bounded context and control record.
 */
public record BianMappingContract(
        String requirementId,
        BianServiceDomain serviceDomain,
        String controlRecord,
        String boundedContext,
        boolean cdeScoped
) {}
