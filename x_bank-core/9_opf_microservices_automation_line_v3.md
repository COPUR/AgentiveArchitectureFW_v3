# Part 9: Open Finance Domain Automation Line - Agents 6 to 10

## 9.1 Purpose

This extension closes the gap between the Agent-FTE Managed Harness and the ACL / Mediator layer. The harness now has a dedicated **Open Finance domain automation line** that turns approved Jira, Confluence, Nebras, CMDB, and HITL inputs into governed OPF microservice HLD/LLD artifacts, DevSecOps evidence, data requirements, and SRE release backlog. OPF is a regulated domain specialization of EA-Agentive-Platform, not the platform identity. Those enterprise inputs are not passed straight into agent prompts; the decoupled ECA layer first packages them as a Context Profile with policy, provenance, freshness, classification, and trust-score controls.

The new line is implemented as dynamic harness tools, not as a second orchestration model:

- `agent6_opf_microservice_architect`
- `agent7_fullstack_devsecops`
- `agent8_data_architect`
- `agent9_sre_reviewer`
- `agent10_business_architect`

## 9.2 Source-Calibrated Pattern Skillset

The pattern catalogue is encoded in `src/main/java/com/xbank/harness/architecture/skillset/OpfArchitectureSkillset.java`. It is calibrated from:

- `https://github.com/iluwatar/java-design-patterns`
- `https://github.com/devsecops/awesome-devsecops`
- `https://github.com/hahwul/DevSecOps`
- `https://github.com/praveensirvi1212/DevSecOps-project`
- `https://github.com/devopsbulletin/devops-roadmap`
- `https://github.com/microservices-patterns/ftgo-application`
- `https://github.com/mfornos/awesome-microservices`
- `https://github.com/rodrigorodrigues/microservices-design-patterns`
- `https://github.com/sqshq/piggymetrics`
- `https://github.com/quantmind/awesome-open-finance`
- `https://github.com/OpenBankProject/OBP-API`
- `https://github.com/finos`
- `https://github.com/last9/awesome-sre-agents`
- `https://github.com/dastergon/awesome-sre`
- `https://github.com/envoyproxy/envoy`
- `https://github.com/ozoneapi/nebras-api-specs`

The repository-specific skillset applies these patterns to UAECB-regulated Open Finance/OPF domains:

| Pattern | OPF Usage | Mandatory Control |
| :--- | :--- | :--- |
| Hexagonal Architecture with DDD | Default Spring Boot package and dependency direction for each OPF microservice. | Domain model has no direct HTTP, JPA, Kafka, or CMDB dependencies. |
| Anti-Corruption Layer | Translates Agent-FTE, Nebras, Jira, Confluence, CMDB, and downstream vocabulary into OPF domain commands. | Mapping provenance and schema translation tests are required. |
| Mediator | Coordinates downstream and aggregate interactions without direct service-to-service coupling. | Commands are idempotent and audited. |
| CQRS with Transactional Outbox | Separates write model from Silver Copy projections and publishes durable events. | Outbox handlers are replayable and idempotent. |
| Saga with Compensating Actions | Coordinates multi-service OPF workflows without distributed database locking. | Every step has idempotency, state transition events, and compensation. |
| Database per Service | Keeps OPF write models independently deployable and migratable. | Cross-service database reads are prohibited. |
| Event-Sourced Audit Trail | Preserves regulated state transitions and can rebuild projections. | Events carry schema version, actor, timestamp, purpose, and replay runbook. |
| Silver Copy Read Model | Provides governed operational read models for resilience, reporting, and reconciliation. | Lineage, trust score, retention, and reconciliation lag are stored. |
| Field-Level Provenance and Access | Tracks regulated field changes and enforces read/write roles. | Consent-cached ABAC, readRole/writeRole, masking, and provenance are testable. |
| Projection and Indexing Plan | Makes query surfaces explicit for reporting, reconciliation, and audit. | Non-indexed filters are rejected before implementation. |
| Circuit Breaker, Bulkhead, and Backpressure | Sizes load and failure boundaries from Nebras reports plus HITL estimates. | Fail closed for regulated operations. |
| Data Mapper and Repository | Keeps persistence and event payloads independent from domain objects. | Migrations and explicit mappers are mandatory. |
| DevSecOps Gated Delivery | Converts stack and destination into security evidence and release gates. | Critical security gates block release by default. |
| SRE Error Budget Review | Uses SLOs and DORA signals to plan reliability work for the next release. | Error budget and rollback readiness drive release decisions. |
| SRE Agent Runbook and RCA Loop | Uses agentic SRE workflows for triage, RCA, runbook execution, postmortems, and backlog creation. | Human approval is required before rollback, traffic isolation, data repair, or partner notification. |
| Nebras OPF T-Shirt Sizing | Converts Nebras load, API Hub flow, criticality, sensitivity, and DORA evidence into HLD size. | XS/S/M/L/XL decision is recorded in the HLD with drivers. |
| Open Finance API Hub Mapping | Maps TPP, API Hub, LFI, Standards API, Ozone Connect, and OPF bounded-context responsibilities. | Stakeholder and consent traceability are mandatory. |
| Envoy-Style Data Plane Governance | Treats edge and mesh policy as versioned route, authz, rate-limit, canary, and rollback contracts. | Policies are observable and deployable as controlled configuration. |
| FINOS Business Architecture Alignment | Uses open financial services standards for capabilities, domain models, controls, and architecture-as-code. | Capability maps, control evidence, and model-governance risks are linked. |
| ECA Context Profile Contract | Supplies Agent6-Agent10 with only the approved business, technology, data, governance, integration, operational, and people/org context needed for the OPF task. | Every generated artifact carries `context_profile_id`, source provenance, policy decisions, and evidence-pack references. |

## 9.3 Agent Boundary Matrix

| Agent | Responsibility | Inputs | Outputs | HITL Gate |
| :--- | :--- | :--- | :--- | :--- |
| Agent10 Business Architect | Defines Open Finance/OPF business capability, TPP/API Hub/LFI flow, Nebras alignment, Envoy-style gateway posture, and FINOS traceability before technical decomposition. | ECA Context Profile, OPF initiative, Nebras API domain, customer journey, regulatory drivers, gateway pattern, FINOS domain/control model. | Value stream, stakeholder map, Nebras mapping, gateway policies, FINOS alignment, HLD inputs for Agents 6-9, evidence-pack contribution. | Front Deployed Engineer approves capability ownership, Nebras version, gateway policy, and Jira epic decomposition. |
| Agent6 Open Finance Microservices Layer HLD/LLD Software Architect | Designs OPF microservice boilerplate, ACL mappings, mediator commands, outbox topics, Silver Copies, and JVM/resilience guidance. | ECA Context Profile, Nebras load reports, HITL estimation, OPF domain, CMDB topology, downstream list. | HLD, LLD, ports/adapters, mediator contract, Silver Copy plan, JVM profile, evidence-pack contribution. | Front Deployed Engineer approves load estimate, ACL mapping, mediator command names, and Silver Copy policy. |
| Agent7 FullStack Brand-Agnostic DevSecOps | Builds a delivery plan from technology stack and CMDB destination without hard-coding one vendor. | ECA Context Profile, Agent6 HLD/LLD, CMDB destination, stack metadata, compliance class. | SAST/SCA/secrets/SBOM/IaC/image/DAST/policy/release evidence plan, evidence-pack contribution. | CISO/CAB approves risk acceptance and deployment evidence. |
| Agent8 DATA Architect | Validates the LLD against Jira/Confluence data bibles and regulated LFI data lifecycle expectations. | ECA Context Profile, Agent6 LLD, Agent10 capability, approved data bible excerpts, classification, consent model, query needs. | Data requirements, contracts, lifecycle, migration needs, retention, lineage, Silver Copy model, ABAC/provenance controls, projection/indexing plan, evidence-pack contribution. | Data owner approves classification, retention, minimization, consent, field access, and lifecycle handling. |
| SRE Agent9 | Reviews Agent6 LLD and Agent7 evidence with Nebras data, DORA metrics, center-of-excellence pillars, and SLO targets. | ECA Context Profile, LLD, DevSecOps evidence, DORA metrics, Nebras load/API Hub traffic class, data sensitivity, runtime telemetry. | SLOs, JVM tuning, SRE-agent runbooks, error budget review, HLD T-shirt size, next-release Jira add-ons, evidence-pack contribution. | SRE approves SLO, rollback, load-test, operational readiness, and HLD sizing decision. |

## 9.4 Automation Flow

1. ECA pre-flight normalizes Jira, Confluence, CMDB, Nebras, FINOS, policy, telemetry, and RACI sources into a governed Context Profile.
2. Agent1 and Agent2 enrich the Context Requirements Registry with approved requirement, BIAN, topology, and source-confidence entries.
3. Agent10 maps the OPF initiative into business capability, Nebras/API Hub/LFI responsibilities, gateway policy, FINOS vocabulary, and HLD inputs from the Context Profile.
4. Agent6 estimates OPF domain load, creates hexagonal Spring Boot boilerplate guidance, defines ACL ports, and emits mediator/outbox contracts using only approved context.
5. Agent3 validates the proposed LLD against CBUAE, PCI-DSS, GDPR, FAPI2, PII, CDE, and memory write-filter rules.
6. Agent7 maps the technology stack and CMDB destination to brand-agnostic DevSecOps stages and evidence gates.
7. Agent8 verifies that the LLD satisfies data requirements, consent/provenance, projection/indexing, and regulated LFI lifecycle controls.
8. Agent4 pauses the Temporal workflow for required human approval.
9. Agent9 reviews the approved design for SRE readiness, DORA impact, JVM sizing, HLD T-shirt sizing, resilience, and next-release refactoring work.
10. Agent5 continues Semantic Triangle and DORA aggregation after implementation and deployment.
11. ECA receives the Context Evidence Pack containing source provenance, policy decisions, HITL approvals, model/tool runs, quality metrics, and generated artifact references.

## 9.5 ACL and Mediator Contract Rules

- OPF services consume canonical commands from the ACL, never raw Jira, Confluence, Nebras, CMDB, or downstream payloads.
- ACL mappings must reference the ECA `context_profile_id`, approved source references, and policy/provenance decisions used to derive the canonical vocabulary.
- Mediator commands carry command id, source, regulatory classification, idempotency key, requested action, and compensating action.
- Outbox events carry event id, aggregate id, schema version, source hash, trust score, and Silver Copy projection hints.
- Direct cross-service database reads are prohibited. Silver Copies and mediator query APIs are the only approved read-side integration patterns.
- Business capabilities from Agent10 define the canonical language for ACL mappings before Agent6 emits ports and commands.

## 9.6 Operational Excellence Controls

- Estimate peak TPS from Nebras reports, HITL complexity factor, downstream count, and safety headroom.
- Define timeout budgets per downstream and bounded executor pools per mediator/outbox path.
- Select JVM profile from load tier: G1 for standard, tuned G1 or ZGC evaluation for high-throughput OPF services.
- Expose OPF SLOs: availability, latency, error budget burn, mediator failure rate, outbox backlog, and Silver Copy reconciliation lag.
- Create Jira add-ons for next-release reliability work rather than hiding operational debt inside the initial feature ticket.
- Agent9 records XS/S/M/L/XL HLD T-shirt sizing per OPF microservice using peak TPS, API Hub traffic class, availability target, business criticality, data sensitivity, latency, MTTR, change failure rate, and error-budget burn rate.
- SRE-agent recommendations can triage, explain, and draft remediation, but rollback, traffic isolation, data repair, and partner/regulator notifications remain HITL-gated.
- Context Evidence Pack references are mandatory for HLD/LLD sign-off, DevSecOps release gates, data owner approvals, and SRE production-readiness decisions.
