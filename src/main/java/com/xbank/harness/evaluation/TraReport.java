package com.xbank.harness.evaluation;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Structured Targeted Risk Analysis (TRA) artifact record with deterministic JSON serialization.
 */
public record TraReport(
        @JsonProperty("tra_id") String traId,
        @JsonProperty("workflow_id") String workflowId,
        @JsonProperty("framework") String framework,
        @JsonProperty("verdict") String verdict,
        @JsonProperty("risk_score") int riskScore,
        @JsonProperty("debt_index") double debtIndex,
        @JsonProperty("findings") List<String> findings,
        @JsonProperty("generated_at") Instant generatedAt
) {

    private static final ObjectMapper DETERMINISTIC_MAPPER = new ObjectMapper()
            .registerModule(new SimpleModule().addSerializer(Instant.class, ToStringSerializer.instance))
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);

    public TraReport {
        if (traId == null || traId.isBlank()) {
            throw new IllegalArgumentException("traId must not be blank.");
        }
        if (workflowId == null || workflowId.isBlank()) {
            throw new IllegalArgumentException("workflowId must not be blank.");
        }
        if (framework == null || framework.isBlank()) {
            throw new IllegalArgumentException("framework must not be blank.");
        }
        if (verdict == null || verdict.isBlank()) {
            throw new IllegalArgumentException("verdict must not be blank.");
        }
        if (riskScore < 0 || riskScore > 100) {
            throw new IllegalArgumentException("riskScore must be between 0 and 100.");
        }
        if (Double.isNaN(debtIndex) || Double.isInfinite(debtIndex) || debtIndex < 0.0) {
            throw new IllegalArgumentException("debtIndex must be a non-negative finite number.");
        }
        findings = findings == null ? List.of() : List.copyOf(findings);
        generatedAt = generatedAt == null ? Instant.now() : generatedAt;
    }

    public String toJson() {
        return toJson(DETERMINISTIC_MAPPER);
    }

    public String toJson(ObjectMapper mapper) {
        try {
            return mapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize TraReport to JSON.", e);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String traId;
        private String workflowId;
        private String framework = "CBUAE-OPEN-FINANCE";
        private String verdict = "PASS";
        private int riskScore;
        private double debtIndex;
        private final List<String> findings = new ArrayList<>();
        private Instant generatedAt = Instant.now();

        public Builder traId(String traId) {
            this.traId = traId;
            return this;
        }

        public Builder workflowId(String workflowId) {
            this.workflowId = workflowId;
            return this;
        }

        public Builder framework(String framework) {
            this.framework = framework;
            return this;
        }

        public Builder verdict(String verdict) {
            this.verdict = verdict;
            return this;
        }

        public Builder riskScore(int riskScore) {
            this.riskScore = riskScore;
            return this;
        }

        public Builder debtIndex(double debtIndex) {
            this.debtIndex = debtIndex;
            return this;
        }

        public Builder addFinding(String finding) {
            if (finding != null && !finding.isBlank()) {
                this.findings.add(finding.trim());
            }
            return this;
        }

        public Builder findings(List<String> findings) {
            this.findings.clear();
            if (findings != null) {
                findings.forEach(this::addFinding);
            }
            return this;
        }

        public Builder generatedAt(Instant generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }

        public TraReport build() {
            return new TraReport(traId, workflowId, framework, verdict, riskScore, debtIndex, findings, generatedAt);
        }
    }
}
