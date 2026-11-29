-- V4: Seed baseline CBUAE, PCI-DSS v4, GDPR, and FAPI2 regulatory compliance rules (idempotent)

INSERT INTO regulatory_rules (id, rule_code, framework, severity, description)
VALUES
    (
        '10000000-0000-4000-8000-000000000001',
        'CBUAE-3-2025-OF-01',
        'CBUAE',
        'CRITICAL',
        'UAE Central Bank Circular 3/2025: Open Finance APIs must enforce FAPI 2.0 with mTLS client certificate binding and DPoP sender-constrained tokens.'
    ),
    (
        '10000000-0000-4000-8000-000000000002',
        'CBUAE-3-2025-PII-02',
        'CBUAE',
        'HIGH',
        'UAE Central Bank Data Protection: Emirates IDs, UAE IBANs, mobile numbers, and customer identifiers must be masked before log emission or persistent memory storage.'
    ),
    (
        '10000000-0000-4000-8000-000000000003',
        'PCI-DSS-V4-REQ-3',
        'PCI-DSS-V4',
        'CRITICAL',
        'PCI-DSS v4.0 Requirement 3: Raw PANs must never be stored in application logs, agent memory, or unencrypted tables; 64-character SHA-256 card tokens are mandatory.'
    ),
    (
        '10000000-0000-4000-8000-000000000004',
        'PCI-DSS-V4-REQ-1-CDE',
        'PCI-DSS-V4',
        'CRITICAL',
        'PCI-DSS v4.0 Requirement 1: Cardholder Data Environment (CDE) routes and databases must remain network-isolated with explicit NetworkPolicy and zero direct bypass paths.'
    ),
    (
        '10000000-0000-4000-8000-000000000005',
        'GDPR-ART-32-ENC',
        'GDPR',
        'HIGH',
        'GDPR Article 32: Persisted session memory and audit payloads containing personal data context must be encrypted at rest using authenticated AES-256-GCM encryption.'
    ),
    (
        '10000000-0000-4000-8000-000000000006',
        'FAPI2-DPOP-REPLAY-01',
        'FAPI2',
        'CRITICAL',
        'FAPI 2.0 Security Profile: DPoP proof JWTs must declare typ=dpop+jwt, match HTTP htm/htu, verify iat freshness within clock skew, and reject replayed jti identifiers.'
    )
ON CONFLICT (rule_code) DO NOTHING;
