-- V3: Audit trail and Targeted Risk Analysis (TRA) governance tables

CREATE TABLE IF NOT EXISTS tbl_tra_reports (
    tra_id VARCHAR(96) PRIMARY KEY,
    workflow_id VARCHAR(128) NOT NULL,
    framework VARCHAR(64) NOT NULL,
    verdict VARCHAR(32) NOT NULL,
    risk_score INTEGER NOT NULL,
    debt_index DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    payload_json JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_tra_risk_score CHECK (risk_score >= 0 AND risk_score <= 100),
    CONSTRAINT chk_tra_verdict CHECK (verdict IN ('PASS', 'PASS_WITH_REMEDIATION', 'BLOCKED'))
);

CREATE INDEX IF NOT EXISTS idx_tbl_tra_reports_workflow ON tbl_tra_reports (workflow_id);
CREATE INDEX IF NOT EXISTS idx_tbl_tra_reports_framework ON tbl_tra_reports (framework, created_at DESC);

CREATE TABLE IF NOT EXISTS tbl_cab_audit_log (
    audit_id UUID PRIMARY KEY,
    workflow_id VARCHAR(128) NOT NULL,
    task_id VARCHAR(64) NOT NULL,
    voter_id VARCHAR(128) NOT NULL,
    voter_role VARCHAR(64) NOT NULL,
    approved BOOLEAN NOT NULL,
    rationale TEXT,
    decided_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_tbl_cab_audit_workflow ON tbl_cab_audit_log (workflow_id, decided_at DESC);
