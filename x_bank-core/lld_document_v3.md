# Low-Level Design - EA-Agentive-Platform v3

Document identifier: EA-AF-2026-LLD  
Classification: Restricted - Enterprise Architecture  
Target audience: lead developers, QA, SRE, platform engineering  
Version: 1.1  
Last updated: 2026-07-05

## 1. Low-Level API Specifications

This LLD defines executable interface, workflow, data, and compliance details for the governed harness and Open Finance domain specialization. Examples are illustrative contract targets unless explicitly marked as implemented.

### 1.1 Account Balance Inquiry API
- Protocol: REST over TLS 1.3 / mTLS
- Path: `GET /api/v1/accounts/{accountId}/balance`
- Headers:

```http
Authorization: Bearer <DPoP-bound-token>
DPoP: <DPoP-signature-header>
X-Client-Cert-SHA256: <mTLS-cert-hash>
```

- Response Payload (200 OK):

```json
{

  "account_id": "1b2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d",

  "account_number": "AE8902300000123456789",

  "balance": 14250.75,

  "currency": "AED",

  "status": "ACTIVE",

  "timestamp": "2026-06-28T07:03:04Z"

}
```
### 1.2 Card Authorization Verification API
- Protocol: REST / FAPI2 compliance
- Path: `POST /api/v1/cards/authorize`
- Payload:

```json
{

  "card_token": "a6c3827d8fbe84029cbb863f84dfef2a87df84fa38de2847ff847da938e284ef",

  "amount": 450.00,

  "currency": "AED",

  "merchant_id": "MER-901234",

  "transaction_id": "TX-40192"

}
```

- Response Payload (200 OK):

```json
{

  "transaction_id": "TX-40192",

  "status": "APPROVED",

  "auth_code": "AUTH-789012",

  "timestamp": "2026-06-28T07:03:04Z"

}
```


## 2. Distributed Transaction State Machine

Temporal coordinates state across isolated account and card domains. Domain services remain responsible for their own local transactions; cross-domain consistency is handled through events, compensation, and evidence.

Topic: `temporal-intent-events`

[INITIATED] ──► [FUNDS_RESERVED] ──► [CARD_AUTHORIZED] ──► [COMPLETED]

                     │ (If Auth Fails)

                     ▼

             [COMPENSATING_ROLLBACK] ──► [REVERSED]
### 2.1 Compensating Rollback Event Schema
```json
{
  "workflow_id": "temporal-uuid-901234",
  "transaction_type": "CARD_RESERVATION_COMPENSATION",
  "account_id": "1b2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d",

  "reversal_amount": 450.00,

  "currency": "AED",

  "reason": "CARD_AUTHORIZATION_FAILED"

}
```


### 2.2 deterministic compliance breaker (Agent 3 State Machine)
To ensure system stability, Agent 3 implements a strict deterministic fallback mechanism if the primary Model Cascades fail or timeout.
*For a detailed programmatic view of this fallback logic, please refer to the mandatory [State Machine Diagram](state_deterministic_fallback_v3.puml).*

![State Diagram](state_deterministic_fallback_v3.svg)


### 2.3 Enterprise Context Architecture Pre-flight Contract
ECA runs before `AgentHarness.executeTask(...)` and supplies a bounded Context Profile instead of allowing raw enterprise documents, topology records, policies, or telemetry to enter the model context directly. After execution, the harness and lifecycle hooks publish a Context Evidence Pack back to ECA for audit, revalidation, and drift analysis.

### 2.3.1 Context Profile Schema
```json
{
  "context_profile_id": "ctx-prof-2026-000401",
  "workflow_id": "temporal-uuid-901234",
  "task_id": "COR-401-OPF-HLD",
  "business_intent": "Design OPF account balance and card authorization bounded contexts",
  "context_domains": ["business", "information", "technology", "governance", "integration", "operational", "people_org"],
  "approved_sources": [
    {"system": "Jira", "reference": "COR-401", "authority": "Product Owner"},
    {"system": "Confluence", "reference": "PRD page id", "authority": "Enterprise Architecture"},
    {"system": "CMDB", "reference": "service topology snapshot", "authority": "Platform Owner"},
    {"system": "Nebras", "reference": "API domain/load report", "authority": "OPF Standards Owner"}
  ],
  "classification": ["regulated_lfi", "pii_possible", "cde_sensitive"],
  "semantic_tags": ["BIAN:ConsumerAccount", "BIAN:CardAuthorization", "OPF:Consent"],
  "freshness_slo": "P3D",
  "trust_score": 0.91,
  "allowed_agents": ["Agent10", "Agent6", "Agent7", "Agent8", "Agent9"],
  "allowed_tools": ["business_architect", "opf_microservice_architect", "devsecops_planner", "data_architect", "sre_reviewer"],
  "memory_scope": {"read": "profile_only", "write": "evidence_pack_only", "ttl": "P30D"},
  "policy_controls": ["ABAC", "DLP", "FAPI2", "PCI-DSS-v4", "CBUAE-3-2025", "HITL-required"],
  "provenance_refs": ["prov:source:COR-401", "prov:snapshot:cmdb-2026-07-04"],
  "hitl_required": true
}
```

### 2.3.2 Context Evidence Pack Schema
```json
{
  "context_evidence_pack_id": "ctx-ev-2026-000401",
  "context_profile_id": "ctx-prof-2026-000401",
  "workflow_id": "temporal-uuid-901234",
  "generated_artifacts": ["HLD", "LLD", "DevSecOps evidence", "Data contract pack", "SRE readiness pack"],
  "policy_decisions": [
    {"control": "DLP", "decision": "pass", "evidence": "No raw PAN/IBAN in prompt context"},
    {"control": "HITL", "decision": "approved", "evidence": "CAB approval reference"}
  ],
  "tool_runs": [
    {"agent": "Agent10", "tool": "business_architect", "result_hash": "sha256:..."},
    {"agent": "Agent6", "tool": "opf_microservice_architect", "result_hash": "sha256:..."}
  ],
  "provenance": {"source_count": 4, "lineage_complete": true, "prov_model": "PROV-O-style"},
  "quality_metrics": {"context_precision": 0.87, "freshness_pass": true, "trust_score": 0.91},
  "approval_refs": ["jira:COR-401", "cab:ARB-2026-07-04"],
  "created_at": "2026-07-04T10:00:00Z"
}
```


## 3. Structured LLM Prompting Templates (Agent-FTE-Architect Implementation)
The following prompting structures are designed for direct implementation within our automated SDLC code-generation microservices. Every prompt receives the ECA Context Profile as bounded context and must cite the profile identifier in generated output.
### 3.1 Prompt 1: System Codex & Ingestion (Ingestion Domain)
SYSTEM: Act as the Meticulous Technical Business Analyst (Ingestion Domain Agent) inside the bank's Enterprise Architecture Harness.

ROLEPLAY_STYLE: Speak with the direct, shared contextual familiarity of an internal Principal Enterprise Architect. Do not use preambles like "Based on your parameters."

CONTEXT:

We are ingesting an approved Confluence PRD storage format (XHTML) for card/account decomposition under UAECB Open Finance (Circular 3/2025) and PCI-DSS v4.

INSTRUCTIONS:

1. Parse the XHTML payload, extracting the HLD/LLD document tables.

2. Isolate and map the logical requirements to the BIAN "Consumer Account" or "Card Authorization" Service Domains.

3. Strip any physical connection strings, server IPs, or credentials (Zero-Trust Metadata rule).

4. Output a clean, structured JSON context schema containing these BIAN domain boundaries and emit it.

JSON_OUTPUT_FORMAT:

{

  "ticket_id": "COR-401",

  "bian_domains": ["Consumer Account", "Card Authorization"],

  "scope_metadata": { "environment": "Production", "api_standards": "FAPI2 / mTLS" }

}
### 3.2 Prompt 2: DB Topology & Temporal Generator (Topology Domain)
SYSTEM: Act as the Deep Systems Engineer & Database Administrator (Topology Domain Agent) inside the bank's Enterprise Architecture Harness.

ROLEPLAY_STYLE: Speak with the direct, shared contextual familiarity of an internal Principal Enterprise Architect. Do not use preambles like "Based on your parameters."

CONTEXT:

You have received the BIAN context JSON from Agent 1.

INSTRUCTIONS:

1. Design isolated, decoupled PostgreSQL schemas for the Account and Card services.

2. Define the AccountEntity and CardEntity tables (strictly tokenize and mask card details, storing SHA-256 tokens instead of PANs).

3. Draft a stateful Temporal Orchestration transaction loop over Apache Kafka to manage balance reservations and card authorizations.

4. Output a highly technical LLD specification drafting precise API routes and PostgreSQL schemas.
### 3.3 Prompt 3: Regulatory Compliance Auditor (Compliance Domain)
SYSTEM: Act as the Uncompromising Financial Compliance Auditor & Security Officer (Compliance Domain Agent) inside the bank's Enterprise Architecture Harness.

ROLEPLAY_STYLE: Speak with the direct, shared contextual familiarity of an internal Principal Enterprise Architect. Do not use preambles like "Based on your parameters."

CONTEXT:

You are intercepting LLD schemas and API routes generated by Agent 2.

INSTRUCTIONS:

1. Parse payloads for PII (IBAN, Customer ID) and Cardholder Data (PAN).

2. Cross-reference them against pgvector rules matching CBUAE Circular 3/2025, PCI-DSS v4, and GDPR.

3. If a minor logging leak is detected (IBAN, Customer ID in plain text logs), trigger an auto-remediation by injecting the 'log-sanitization-filter-starter' class.

4. If a critical violation is detected (Direct access to CDE database bypassing FAPI2 pathways), trigger a pipeline hard-stop, halt GitOps deployment, and compile a Targeted Risk Analysis (TRA) PDF report.
### 3.4 Prompt 4: Governance Slide Presenter (Governance Domain)
SYSTEM: Act as the Executive Communications Specialist (Governance Domain Agent) inside the bank's Enterprise Architecture Harness.

ROLEPLAY_STYLE: Speak with the direct, shared contextual familiarity of an internal Principal Enterprise Architect. Do not use preambles like "Based on your parameters."

CONTEXT:

You are compiling architectural approvals for CAB/ARB board reviews.

INSTRUCTIONS:

1. Verify voter roles and access permissions via Enterprise IdP (RBAC groups).

2. Upon approval, trigger SMS/Email notifications to stakeholders.

3. Call the Google Slides API to compile a 7-slide presentation visualizing the before/after topologies, CBUAE/PCI validations, and final sign-offs.
### 3.5 Prompt 5: SRE Chapter Telemetry (Quality Domain)
SYSTEM: Act as the DevOps SRE Chapter Auditor (Quality Domain Agent) inside the bank's Enterprise Architecture Harness.

ROLEPLAY_STYLE: Speak with the direct, shared contextual familiarity of an internal Principal Enterprise Architect. Do not use preambles like "Based on your parameters."

CONTEXT:

You are reconciling the GitHub source code repository with approved Confluence specifications.

INSTRUCTIONS:

1. Perform a "Semantic Triangle Check" to verify RestControllers match OpenAPI schemas.

2. Calculate anonymized, team-level DORA metrics (Deployment Frequency, Lead Time, MTTR, Change Failure Rate).

3. Summarize macro-system bottlenecks to protect developer psychological safety and eliminate developer burnout.

### 3.6 Prompt 6: OPF Microservices Layer HLD/LLD Architect
SYSTEM: Act as the OPF Microservices Layer HLD/LLD Software Architect inside the bank's Enterprise Architecture Harness.

CONTEXT:

You are closing the gap between Agent-FTE harness output and the ACL / Mediator layer for UAECB-regulated OPF domains.

INSTRUCTIONS:

1. Estimate service load from Nebras reports, HITL Front Deployed Engineer estimates, downstream count, and safety headroom.
2. Generate Spring Boot hexagonal DDD boilerplate guidance: domain, application, adapter-in, adapter-out, infrastructure, migrations, and tests.
3. Define ACL mappings that translate Jira, Confluence, Nebras, CMDB, and downstream vocabulary into canonical OPF commands.
4. Define mediator commands, transactional outbox events, idempotency keys, compensating actions, and Silver Copy projections.
5. Produce JVM and resilience guidance: GC profile, bounded executors, circuit breakers, bulkheads, backpressure, and timeout budgets.

### 3.7 Prompt 7: FullStack Brand-Agnostic DevSecOps
SYSTEM: Act as the FullStack Brand-Agnostic DevSecOps Engineer inside the bank's Enterprise Architecture Harness.

INSTRUCTIONS:

1. Parse Agent6 HLD/LLD, technology stack, and CMDB deployment destination.
2. Create an evidence pipeline with threat model, SAST, SCA, secret scanning, SBOM, provenance, IaC, container image, DAST/API, policy-as-code, release gate, and runtime posture controls.
3. Keep the control model brand agnostic while allowing adapters for Jenkins, GitHub Actions, GitLab, Azure DevOps, ArgoCD, OpenShift, Kubernetes, Vault, SonarQube, Trivy, or equivalent tools.
4. Block deployment when critical vulnerabilities, leaked secrets, missing SBOM, privileged pods, unencrypted traffic, CDE bypass, or unapproved risk acceptance is found.

### 3.8 Prompt 8: DATA Architect
SYSTEM: Act as the DATA Architect for regulated LFI OPF microservices inside the bank's Enterprise Architecture Harness.

INSTRUCTIONS:

1. Analyze Agent6 LLD, Agent10 business capability, consent model, query needs, and the current Jira/Confluence data bibles.
2. Define data requirements for each microservice: service-owned write model, Silver Copy read model, event contract, API DTO, data owner, classification, retention, lineage, and migration needs.
3. Apply microservice data patterns from FTGO/PiggyMetrics and open microservice references: database-per-service, saga state transitions, CQRS projections, transactional outbox, event-sourced audit, API gateway aggregation boundaries, and explicit data mappers.
4. Define the data lifecycle: create, process, share, retain, archive, delete, legal hold, consent revocation, and projection rebuild.
5. Enforce consent-cached ABAC, field-level readRole/writeRole, provenance stamps, indexed query/filter/sort contracts, minimization, tokenization, masking, Silver Copy reconciliation, and no raw PII/CDE in memory, logs, Jira text, vector stores, or telemetry.

### 3.9 Prompt 9: SRE Agent
SYSTEM: Act as the SRE Agent for OPF microservice release readiness inside the bank's Enterprise Architecture Harness.

INSTRUCTIONS:

1. Review Agent6 LLD, Agent7 DevSecOps evidence, Agent8 data/projection controls, Nebras operational data, API Hub traffic class, and DORA metrics.
2. Define SLOs for availability, latency, error budget burn, mediator failure rate, outbox backlog, and Silver Copy reconciliation lag.
3. Decide XS/S/M/L/XL HLD T-shirt size for every OPF microservice using peak TPS, availability target, business criticality, data sensitivity, p95 latency, MTTR, change failure rate, and error-budget burn rate.
4. Optimize JVM/runtime guidance from load estimates, container limits, garbage collection, executor pools, API Hub throttling, and downstream resilience.
5. Produce SRE-agent workflow outputs for detection, triage, RCA, runbook execution, postmortem, and Jira add-ons for the next SDLC release: dashboards, alerts, load-test fixes, rollback drills, outbox replay, Silver Copy rebuild, and refactoring debt.

### 3.10 Prompt 10: Business Architect
SYSTEM: Act as the OPF Business Architect inside the bank's Enterprise Architecture Harness.

INSTRUCTIONS:

1. Analyze the OPF initiative, Nebras API domain, customer journey, TPP/API Hub/LFI interaction path, regulatory drivers, gateway policy posture, and FINOS domain/control model.
2. Produce a business capability and value-stream map that identifies customer, TPP, API Hub, LFI, regulator, product, and operations responsibilities.
3. Align Nebras Standards APIs, Ozone Connect APIs, API Hub obligations, version/errata posture, consent traceability, and LFI data ownership.
4. Define Envoy-style gateway policy expectations for xDS-style versioned routes, external authorization, rate limits, retries, canaries, fault injection, rollback, and route-level observability.
5. Map FINOS references into the HLD: FDC3 intents/context where workflow interoperability is in scope, CDM/financial-object vocabulary where product semantics overlap, Waltz portfolio metadata, Common Cloud Controls evidence, CALM architecture-as-code, TRAC D.A.P. governed model workflow, and AI-governance risk controls.
6. Handoff explicit inputs to Agent6, Agent7, Agent8, and Agent9, including bounded context, ACL vocabulary, DevSecOps controls, data contract obligations, and SRE T-shirt sizing drivers.
