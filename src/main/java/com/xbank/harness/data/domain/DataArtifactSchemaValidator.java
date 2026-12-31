package com.xbank.harness.data.domain;

import com.xbank.harness.compliance.domain.EmbeddingVector;
import com.xbank.harness.evaluation.TraReport;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure domain validator enforcing schema contracts across PRD, BIAN, LLD, Compliance, TRA, and RTM artifacts.
 */
public final class DataArtifactSchemaValidator {

    private static final Pattern FLYWAY_VERSION_PATTERN = Pattern.compile("^V[1-9][0-9]*$");
    private static final Set<String> ALLOWED_PRIORITIES = Set.of("P0", "P1", "P2", "P3");
    private static final Set<String> ALLOWED_RTM_STATUSES = Set.of("DRAFT", "VERIFIED", "APPROVED");

    public SchemaValidationResult validatePrdTask(PrdTaskContract prd) {
        List<String> errors = new ArrayList<>();
        if (prd == null) {
            return SchemaValidationResult.ofErrors(List.of("PrdTaskContract must not be null."));
        }
        requireNonBlank(prd.taskId(), "prd.taskId", errors);
        requireNonBlank(prd.agentId(), "prd.agentId", errors);
        requireNonBlank(prd.taskType(), "prd.taskType", errors);
        requireNonBlank(prd.summary(), "prd.summary", errors);
        if (prd.bianDomain() == null) {
            errors.add("prd.bianDomain must not be null.");
        }
        if (prd.acceptanceCriteria().isEmpty() || prd.acceptanceCriteria().stream().anyMatch(DataArtifactSchemaValidator::isBlank)) {
            errors.add("prd.acceptanceCriteria must contain at least one non-blank criterion.");
        }
        if (prd.priority() == null || !ALLOWED_PRIORITIES.contains(prd.priority())) {
            errors.add("prd.priority must be one of P0..P3.");
        }
        return SchemaValidationResult.ofErrors(errors);
    }

    public SchemaValidationResult validateBianMapping(BianMappingContract bian) {
        List<String> errors = new ArrayList<>();
        if (bian == null) {
            return SchemaValidationResult.ofErrors(List.of("BianMappingContract must not be null."));
        }
        requireNonBlank(bian.requirementId(), "bian.requirementId", errors);
        if (bian.serviceDomain() == null) {
            errors.add("bian.serviceDomain must not be null.");
        }
        requireNonBlank(bian.controlRecord(), "bian.controlRecord", errors);
        requireNonBlank(bian.boundedContext(), "bian.boundedContext", errors);
        return SchemaValidationResult.ofErrors(errors);
    }

    public SchemaValidationResult validateLldSchema(LldSchemaContract lld) {
        List<String> errors = new ArrayList<>();
        if (lld == null) {
            return SchemaValidationResult.ofErrors(List.of("LldSchemaContract must not be null."));
        }
        requireNonBlank(lld.schemaId(), "lld.schemaId", errors);
        requireNonBlank(lld.serviceName(), "lld.serviceName", errors);
        requireNonBlank(lld.tableName(), "lld.tableName", errors);
        if (lld.migrationVersion() == null || !FLYWAY_VERSION_PATTERN.matcher(lld.migrationVersion()).matches()) {
            errors.add("lld.migrationVersion must match Flyway version pattern V<N>.");
        }
        if (lld.columns().isEmpty() || lld.columns().stream().anyMatch(DataArtifactSchemaValidator::isBlank)) {
            errors.add("lld.columns must contain at least one non-blank column name.");
        }
        if (!lld.crossDatabaseForeignKeys().isEmpty()) {
            errors.add("lld.crossDatabaseForeignKeys forbidden: cross-database foreign keys violate database-per-service isolation.");
        }
        if (lld.pgVectorDimension() != null && lld.pgVectorDimension() != EmbeddingVector.EXPECTED_DIMENSIONS) {
            errors.add("lld.pgVectorDimension must equal " + EmbeddingVector.EXPECTED_DIMENSIONS
                    + " when declared (got " + lld.pgVectorDimension() + ").");
        }
        return SchemaValidationResult.ofErrors(errors);
    }

    public SchemaValidationResult validateComplianceDecision(ComplianceDecision decision) {
        List<String> errors = new ArrayList<>();
        if (decision == null) {
            return SchemaValidationResult.ofErrors(List.of("ComplianceDecision must not be null."));
        }
        requireNonBlank(decision.decisionId(), "compliance.decisionId", errors);
        if (decision.verdict() == null) {
            errors.add("compliance.verdict must not be null.");
        } else if (decision.verdict() == ComplianceVerdict.HARD_STOP_CDE_VIOLATION && !decision.cdeBlocked()) {
            errors.add("compliance.cdeBlocked must be true when verdict is HARD_STOP_CDE_VIOLATION.");
        }
        return SchemaValidationResult.ofErrors(errors);
    }

    public SchemaValidationResult validateTraReport(TraReport tra) {
        List<String> errors = new ArrayList<>();
        if (tra == null) {
            return SchemaValidationResult.ofErrors(List.of("TraReport must not be null."));
        }
        if (tra.findings().isEmpty()) {
            errors.add("tra.findings must contain at least one governance finding.");
        }
        return SchemaValidationResult.ofErrors(errors);
    }

    public SchemaValidationResult validateRtmEntry(RtmEntryContract rtm) {
        List<String> errors = new ArrayList<>();
        if (rtm == null) {
            return SchemaValidationResult.ofErrors(List.of("RtmEntryContract must not be null."));
        }
        requireNonBlank(rtm.rtmId(), "rtm.rtmId", errors);
        requireNonBlank(rtm.requirementId(), "rtm.requirementId", errors);
        if (rtm.bianDomain() == null) {
            errors.add("rtm.bianDomain must not be null.");
        }
        requireNonBlank(rtm.lldSchemaId(), "rtm.lldSchemaId", errors);
        requireNonBlank(rtm.traId(), "rtm.traId", errors);
        requireNonBlank(rtm.verificationTestRef(), "rtm.verificationTestRef", errors);
        if (rtm.status() == null || !ALLOWED_RTM_STATUSES.contains(rtm.status())) {
            errors.add("rtm.status must be one of DRAFT, VERIFIED, APPROVED.");
        }
        return SchemaValidationResult.ofErrors(errors);
    }

    public SchemaValidationResult validateArtifactBundle(
            PrdTaskContract prd,
            BianMappingContract bian,
            LldSchemaContract lld,
            ComplianceDecision compliance,
            TraReport tra,
            RtmEntryContract rtm
    ) {
        List<String> errors = new ArrayList<>();
        errors.addAll(validatePrdTask(prd).errors());
        errors.addAll(validateBianMapping(bian).errors());
        errors.addAll(validateLldSchema(lld).errors());
        errors.addAll(validateComplianceDecision(compliance).errors());
        errors.addAll(validateTraReport(tra).errors());
        errors.addAll(validateRtmEntry(rtm).errors());
        if (lld != null && rtm != null && !isBlank(rtm.lldSchemaId()) && !rtm.lldSchemaId().equals(lld.schemaId())) {
            errors.add("rtm.lldSchemaId must reference lld.schemaId.");
        }
        if (tra != null && rtm != null && !isBlank(rtm.traId()) && !rtm.traId().equals(tra.traId())) {
            errors.add("rtm.traId must reference tra.traId.");
        }
        return SchemaValidationResult.ofErrors(errors);
    }

    private static void requireNonBlank(String value, String field, List<String> errors) {
        if (isBlank(value)) {
            errors.add(field + " must not be blank.");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
