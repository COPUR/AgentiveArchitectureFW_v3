package com.xbank.harness.data.domain;

/**
 * Typed Requirement Traceability Matrix (RTM) entry linking PRD requirement, BIAN domain, LLD schema, TRA, and tests.
 */
public record RtmEntryContract(
        String rtmId,
        String requirementId,
        BianServiceDomain bianDomain,
        String lldSchemaId,
        String traId,
        String verificationTestRef,
        String status
) {}
