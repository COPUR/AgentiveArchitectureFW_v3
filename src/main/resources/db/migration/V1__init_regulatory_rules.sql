-- V1: Initialize pgvector extension and regulatory_rules table
-- Aligned with com.xbank.harness.compliance.adapter.out.persistence.RegulatoryRuleEntity

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS regulatory_rules (
    id UUID PRIMARY KEY,
    rule_code VARCHAR(64) NOT NULL UNIQUE,
    framework VARCHAR(64) NOT NULL DEFAULT 'GENERAL',
    severity VARCHAR(32) NOT NULL DEFAULT 'HIGH',
    description TEXT NOT NULL,
    embedding vector(1536),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_regulatory_rules_framework ON regulatory_rules (framework);
CREATE INDEX IF NOT EXISTS idx_regulatory_rules_severity ON regulatory_rules (severity);
