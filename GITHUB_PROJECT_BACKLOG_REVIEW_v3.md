# EA-Agentive-Platform v3 GitHub Project Backlog Review

Date: 2026-08-03

## Purpose

This backlog review turns the current EA-Agentive-Platform v3 architecture, implementation journal, risk register, and hardening documents into a GitHub Project execution plan. The intent is to manage the platform as a governed delivery program, not as scattered TODOs.

## Live GitHub Project

- Project: [EA-Agentive-Platform v3 Delivery](https://github.com/users/COPUR/projects/3)
- Repository: [COPUR/AgentiveArchitectureFW_v3](https://github.com/COPUR/AgentiveArchitectureFW_v3)
- Parent epic: [#11 Governed v3 pilot backlog](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/11)
- Synchronized: 2026-08-03

| Sequence | Live issue | Initial stage |
| --- | --- | --- |
| 1 | [#11 Parent governance epic](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/11) | In Progress |
| 2 | [#1 ECA runtime gates](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/1) | Ready |
| 3 | [#10 AI economy ledger](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/10) | Ready |
| 4 | [#8 Security and memory hardening](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/8) | Ready |
| 5 | [#6 Managed runtime consolidation](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/6) | Backlog |
| 6 | [#4 Platform deployability](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/4) | Backlog |
| 7 | [#7 Documentation and diagram CI](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/7) | Backlog |
| 8 | [#2 Governed data baseline](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/2) | Backlog |
| 9 | [#9 Enterprise integration adapters](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/9) | Backlog |
| 10 | [#3 CI quality maturity](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/3) | Backlog |
| 11 | [#5 Governance evidence and dashboards](https://github.com/COPUR/AgentiveArchitectureFW_v3/issues/5) | Backlog |

## Reviewed Sources

- `ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md`
- `IMPLEMENTATION_JOURNAL.md`
- `application_architecture_v3.md`
- `business_architecture_v3.md`
- `data_architecture_v3.md`
- `technology_architecture_v3.md`
- `strategy_and_governance_v3.md`
- `x_bank-core/6_risks_and_tech_debts_v3.md`
- `x_bank-core/12_eca_acceptance_and_rollout_v3.md`
- `x_bank-core/13_ai_economics_and_agent_economy_v3.md`
- `x_bank-core/14_twelve_factor_clean_code_jvm_resilience_v3.md`

## Implemented GitHub Project Shape

Project 3 is the governed delivery board for the v3 pilot backlog.

Implemented fields:

| Field | Values |
| --- | --- |
| Delivery Stage | Backlog, Ready, In Progress, In Review, Blocked, Done |
| Priority | P0, P1, P2, P3 |
| Workstream | ECA, Agent Economy, Security, Runtime, Platform, Data, Quality, Governance, Documentation, Integrations |
| Release Gate | G1 Governed Core, G2 Bounded Pilot, G3 Controlled Scale, G4 Industrial Adoption |
| Risk Class | Regulatory, Security, Cost, Resilience, Delivery, Documentation |
| Agent-FTE Line | Agent1-Agent5 Core, Agent6 Architecture, Agent7 DevSecOps, Agent8 Data, Agent9 SRE, Agent10 Business |

## Delivery Sequencing

| Sequence | Project Gate | Outcome |
| --- | --- | --- |
| 1 | G1 Governed Core | Context, policy, memory, cost, trace, and evidence controls are executable and testable. |
| 2 | G2 Bounded Pilot | A bounded enterprise architecture workflow runs through ECA, Agent-FTE execution, HITL, and evidence pack output. |
| 3 | G3 Controlled Scale | Model routing, metrics, budget policy, adapter ports, and quality gates scale across multiple Jira work items. |
| 4 | G4 Industrial Adoption | CEC dashboards, chargeback/showback, release governance, audit packs, and skill promotion operate repeatably. |

## Live GitHub Issues

The reviewed backlog below is implemented as issues #1 through #11 and classified on Project 3.

### 1. `[P0][Epic] Governed v3 pilot backlog for EA-Agentive-Platform`

Workstream: Governance

Release Gate: G1 Governed Core

Purpose: Parent coordination issue for the v3 hardening backlog.

Acceptance criteria:

- All child backlog items are linked from the epic.
- Each item has priority, workstream, release gate, source documents, and validation evidence.
- CEC/HLD delivery sequence is visible from the GitHub Project board.

### 2. `[P0][ECA] Enforce runtime ContextProfile and ContextEvidencePack gates`

Workstream: ECA

Release Gate: G1 Governed Core

Source evidence:

- `x_bank-core/12_eca_acceptance_and_rollout_v3.md`
- `x_bank-core/11_enterprise_context_architecture_research_v3.md`
- `strategy_and_governance_v3.md`

Scope:

- Enable end-to-end runtime tests for ECA-E2E-001 through ECA-E2E-005.
- Block harness execution when context is denied, expired, over-broad, or missing HITL approval.
- Prevent material HLD, LLD, DevSecOps, data, SRE, or release artifacts from completing without evidence.

Acceptance criteria:

- Production-bound agent task cannot run without an approved current `ContextProfile`.
- Policy denial fails closed before prompt assembly, tool execution, memory write, event publication, or side effect.
- HITL-required context pauses durably and resumes only with approval evidence.
- Every material generated artifact has a complete `ContextEvidencePack`.

Validation:

- Enable and pass ECA runtime acceptance tests.
- Add negative tests for denied and expired context reaching no downstream boundary.

### 3. `[P0][Economy] Persist AI economy ledger and expose governed metering metrics`

Workstream: Agent Economy

Release Gate: G1 Governed Core

Source evidence:

- `x_bank-core/13_ai_economics_and_agent_economy_v3.md`
- `application_architecture_v3.md`
- `technology_architecture_v3.md`

Scope:

- Persist `AiEconomyLedger` events to a governed metering store.
- Emit model call, budget block, token estimate, latency, and cost metrics.
- Add provider-native usage reconciliation in `RestLlmProvider` and future adapters.
- Attach Jira/work item attribution to metering records.

Acceptance criteria:

- Economy records survive process restart.
- Records include session, agent, model profile, work item, estimate, actual usage where available, trace id, epoch timestamps, and budget decision.
- Dashboards can slice by agent, work item, model profile, domain line, and release train.

Validation:

- Unit tests for persisted ledger records.
- Adapter tests for provider-native usage reconciliation.
- Metrics smoke test for model call and budget block counters.

### 4. `[P0][Security] Harden memory, DLP, CDE, and proof validation controls`

Workstream: Security

Release Gate: G1 Governed Core

Source evidence:

- `ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md`
- `x_bank-core/14_twelve_factor_clean_code_jvm_resilience_v3.md`
- `data_architecture_v3.md`

Scope:

- Add memory encryption or replace local file persistence with governed memory storage.
- Add trust scoring before long-term memory writes.
- Extend PII/CHD masking to customer IDs and card tokens.
- Replace DPoP presence checks with real JWS validation.
- Wire `LogSanitizer` into logging interception.

Acceptance criteria:

- Sensitive context cannot be written to memory or logs in raw form.
- Memory writes include trust score, classification, source, and evidence reference.
- CDE route bypass examples fail closed.
- Production startup fails when required security configuration is absent.

Validation:

- Tests for customer ID masking, card token masking, memory encryption/trust scoring, and DPoP validation.
- Negative tests for CDE bypass and untrusted memory writes.

### 5. `[P1][Runtime] Retire legacy workflow scaffolding and enforce typed harness results`

Workstream: Runtime

Release Gate: G2 Bounded Pilot

Source evidence:

- `ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md`
- `application_architecture_v3.md`
- `x_bank-core/14_twelve_factor_clean_code_jvm_resilience_v3.md`

Scope:

- Remove or quarantine legacy `src/main/java/com/xbank/harness/services` and unsupported `src/main/java/com/xbank/harness/agents` methods.
- Keep `AgentHarness` and `ManagedHarnessWorkflowImpl` as the single v3 runtime path.
- Replace string status matching with typed result objects and enums.
- Move hardcoded `AgentConfiguration` defaults into configuration or persistence.

Acceptance criteria:

- There is one documented Temporal workflow path.
- Kafka listener starts the selected managed-harness workflow.
- No active Spring bean exposes unsupported activity methods.
- Runtime decisions use typed results instead of string status conventions.

Validation:

- Temporal workflow tests.
- Architecture test preventing reintroduction of unsupported legacy beans.

### 6. `[P1][Platform] Add actuator probes, Kubernetes hardening, and deployability controls`

Workstream: Platform

Release Gate: G2 Bounded Pilot

Source evidence:

- `technology_architecture_v3.md`
- `x_bank-core/14_twelve_factor_clean_code_jvm_resilience_v3.md`
- `ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md`

Scope:

- Add actuator health/readiness endpoints and Kubernetes probes.
- Add missing Redis/PostgreSQL headless services.
- Pin container images.
- Add resource requests/limits, service accounts, NetworkPolicies, ConfigMaps, and Secret boundaries.
- Document external dependencies for Temporal, Kafka/MSK, Kong, IdP, model gateway, Jira, Confluence, Jama, Alfabet, and ArgoCD.

Acceptance criteria:

- OpenShift manifests do not contain plaintext secrets.
- Manifest validation passes in CI.
- Runtime readiness reflects downstream dependency health.
- Local and OpenShift profiles are documented separately.

Validation:

- Kubernetes manifest validation.
- Actuator readiness/liveness smoke tests.
- Profile-specific startup validation tests.

### 7. `[P1][Docs/CI] Automate Markdown link checks and PlantUML render validation`

Workstream: Documentation

Release Gate: G2 Bounded Pilot

Source evidence:

- `ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md`
- `IMPLEMENTATION_JOURNAL.md`
- `README.md`

Scope:

- Add a script or Maven profile to render all PlantUML diagrams.
- Add Markdown link and local artifact validation.
- Verify each `.puml` has matching `.png` and `.svg` renders.
- Prevent stale implementation claims from drifting back into documents.

Acceptance criteria:

- Every `.puml` source renders from a clean checkout.
- Every Markdown link to a local source file resolves.
- CI reports missing renders, stale links, and broken diagram generation.

Validation:

- PlantUML check-only job.
- Markdown link validation job.
- Generated render inventory check.

### 8. `[P2][Data] Add Flyway migrations, governed schema baseline, and typed domain contracts`

Workstream: Data

Release Gate: G3 Controlled Scale

Source evidence:

- `data_architecture_v3.md`
- `ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md`
- `x_bank-core/lld_document_v3.md`

Scope:

- Add Flyway migrations for regulatory rules, audit events, TRA records, account schema, and card/CDE schema.
- Replace `ddl-auto: update` with validated migrations outside local development.
- Implement proper pgvector mapping or explicit JDBC query adapter.
- Add seed regulatory rules for local tests.
- Define DTOs/schemas for PRD tasks, BIAN mappings, LLD schemas, compliance decisions, TRA reports, and RTM entries.

Acceptance criteria:

- Local database setup is reproducible from migrations.
- Mock adapters cannot be used accidentally under production profile.
- Domain services consume and return typed contracts.

Validation:

- Migration tests.
- pgvector adapter tests.
- Schema validation tests for generated PRD/LLD/TRA/RTM artifacts.

### 9. `[P2][Integrations] Implement real Jira, Confluence, Jama, Alfabet, and model-provider adapter ports`

Workstream: Runtime

Release Gate: G3 Controlled Scale

Source evidence:

- `application_architecture_v3.md`
- `business_architecture_v3.md`
- `strategy_and_governance_v3.md`

Scope:

- Add outbound ports for Jira, Confluence, Jama, Alfabet/CMDB, ArgoCD, notification providers, and metering persistence.
- Keep existing mock connectors local/dev only.
- Add native provider adapters where OpenAI-compatible gateways are not acceptable.
- Add signed Jira mutations for create, comment, assign, link, status, commitments, blockers, and follow-ups.

Acceptance criteria:

- Production profile cannot use mock integration adapters.
- Jira update tool can perform signed mutations through an outbound adapter.
- Confluence/Jama/Alfabet adapters expose typed contracts.
- Native model-provider adapters sit behind `LlmProvider`.

Validation:

- Contract tests for adapter ports.
- Local fake-server tests for signed mutations and error handling.

### 10. `[P2][Quality] Raise CI maturity for Temporal, Kafka, pgvector, security, diagrams, and manifests`

Workstream: Quality

Release Gate: G3 Controlled Scale

Source evidence:

- `ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md`
- `x_bank-core/14_twelve_factor_clean_code_jvm_resilience_v3.md`

Scope:

- Add Temporal `TestWorkflowEnvironment` tests.
- Add Kafka listener integration tests.
- Add PostgreSQL/pgvector integration or slice tests.
- Add security filter/controller tests.
- Add Kubernetes manifest validation.
- Add architecture tests for package boundaries.

Acceptance criteria:

- Critical claims have automated tests: security, compliance hard stop, memory filtering, workflow pause/resume, RTM traceability, diagram rendering, and manifest validity.
- CI can establish readiness beyond unit tests.

Validation:

- Unit, slice, integration, architecture, diagram, and manifest checks in CI.

### 11. `[P3][Governance] Generate TRA, DORA, Tech Radar, debt, and CAB audit artifacts`

Workstream: Governance

Release Gate: G4 Industrial Adoption

Source evidence:

- `strategy_and_governance_v3.md`
- `x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`
- `IMPLEMENTATION_JOURNAL.md`

Scope:

- Generate TRA artifacts from compliance outcomes.
- Implement DORA aggregation.
- Implement Tech Radar and technical-debt backlog generation.
- Add CAB identity audit trail.
- Add CEC dashboard views for cost per Jira epic, cost per agent, cost per accepted ADR, and cost per evidence pack.

Acceptance criteria:

- Compliance hard stop can produce a traceable TRA artifact.
- DORA and workload metrics are team-level and anonymized.
- CAB approvals include auditable identity metadata.
- CEC dashboard can show cost, quality, risk, and evidence reuse by work item and agent.

Validation:

- Artifact generation tests.
- Dashboard data contract tests.
- CAB approval audit tests.

## Immediate Handling Recommendation

Start with issues 2, 3, and 4 as the G1 foundation. They protect the core claims of the platform: governed context, governed spend, and governed memory/security. Do not expand agent capability until those controls are executable and measured.

Then move to issues 5, 6, and 7 to make the platform maintainable and pilot-ready. Issues 8 through 11 should follow once the controlled pilot proves the runtime spine.
