package com.xbank.harness.compliance.adapter.out.persistence;

import com.pgvector.PGvector;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.SQLException;
import java.util.UUID;

@Entity
@Table(name = "regulatory_rules")
public class RegulatoryRuleEntity {

    @Id
    private UUID id;

    @Column(name = "rule_code", nullable = false, unique = true)
    private String ruleCode;

    @Column(name = "framework", nullable = false)
    private String framework = "GENERAL";

    @Column(name = "severity", nullable = false)
    private String severity = "HIGH";

    @Column(name = "description", columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "embedding", columnDefinition = "vector(1536)")
    private String embedding;

    public RegulatoryRuleEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getRuleCode() { return ruleCode; }
    public void setRuleCode(String ruleCode) { this.ruleCode = ruleCode; }

    public String getFramework() { return framework; }
    public void setFramework(String framework) { this.framework = framework; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getEmbedding() { return embedding; }
    public void setEmbedding(String embedding) { this.embedding = embedding; }

    public void setPgVector(PGvector vector) {
        this.embedding = vector == null ? null : vector.toString();
    }

    public PGvector toPgVector() {
        if (this.embedding == null || this.embedding.isBlank()) {
            return null;
        }
        try {
            return new PGvector(this.embedding);
        } catch (SQLException e) {
            throw new IllegalArgumentException("Invalid pgvector literal stored on regulatory rule: " + ruleCode, e);
        }
    }
}
