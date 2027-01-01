# Product Backlog — AgentiveArchitectureFW_v3 (TOGAF 10 ADM Aligned)

**Source Review:** [TOGAF 10 ADM Cycle Review](docs/togaf_adm_cycle_review_v3.md)  
**Action Checklist:** [TODO.md](TODO.md)  
**Baseline:** Java 26 JVM Runtime (Java 21 bytecode target under Spring Boot `3.2.3`) + Temporal SDK `1.22.3` + ByteBuddy `1.17.5` + JaCoCo `0.8.15` (`80/80` tests passing across 27 test suites)

---

## Epics Overview

| Epic ID | TOGAF ADM Phase | BDAT Domain | Priority | Status | Title |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `EAF-EPIC-01` | Preliminary Phase | Governance / Tech | P0 | `DONE` | Build Baseline, Java 26 Alignment, Artifact Guardrails & ADR Completion |
| `EAF-EPIC-02` | Requirements Mgmt & Phase A | Strategy / Business | P1 | `DONE` | Architecture Vision, Documentation Truth & PRD Schema Contracts |
| `EAF-EPIC-03` | Phase B: Business Architecture | Business | P1 | `IN_PROGRESS` | BIAN Domain Alignment, Scrum ADM Integration & Inbound/Outbound Tool Ports |
| `EAF-EPIC-04` | Phase C: Data Architecture | Data | P0 / P2 | `IN_PROGRESS` | Encrypted Memory Store, PII/CHD Tokenization & Flyway `pgvector` Migrations |
| `EAF-EPIC-05` | Phase C: Application Architecture | Application | P1 / P2 | `IN_PROGRESS` | Managed Harness Consolidation, Typed Domain Models & Open Finance REST Controllers |
| `EAF-EPIC-06` | Phase D: Technology Architecture | Technology | P0 / P2 | `IN_PROGRESS` | CDE Security Verification (`SecurityConfig` / `CdeVerifier`) & HA Kubernetes Hardening |
| `EAF-EPIC-07` | Phase E & F: Solutions & Migration | Migration | P2 | `READY` | Strangler Fig Account/Card Decoupling & Environment Profile Parity |
| `EAF-EPIC-08` | Phase G & H: Governance & Change | Governance | P2 / P3 | `IN_PROGRESS` | Semantic Triangle Gates, TRA Evidence Generation, DORA Metrics & Tech Radar |

---

## User Stories by TOGAF ADM Phase

### Preliminary Phase (`EAF-EPIC-01`)
- **`EAF-US-001`** *(Priority: P0 | Status: `DONE` | Domain: Technology)*  
  **Validate Maven toolchain on Java 26 JVM with Java 21 bytecode target, ByteBuddy `1.17.5`, and JaCoCo `0.8.15`.**  
  *Acceptance Criteria:* `mvn clean test` and `mvn -DskipTests package` pass on JDK 26; `maven-enforcer-plugin` enforces Java `[21,)`; `.gitignore` blocks compiled bytecode and runtime artifacts.
- **`EAF-US-002`** *(Priority: P0 | Status: `DONE` | Domain: Governance)*  
  **Reconcile ADRs in [`x_bank-core/2_strategic_decisions_v3.md`](x_bank-core/2_strategic_decisions_v3.md).**  
  *Acceptance Criteria:* `ADR-004` includes Context, Decision, Consequences, and Implementation Evidence; `ADR-005` (Managed Harness Runtime) and `ADR-006` (Memory Trust Scoring & Fail-Closed Config Validation) are approved and linked.
- **`EAF-US-003`** *(Priority: P1 | Status: `READY` | Domain: Governance)*  
  **Enforce hexagonal architecture boundary rules with ArchUnit tests.**  
  *Acceptance Criteria:* CI fails if `domain..` packages import `org.springframework..`, `jakarta.persistence..`, or `io.temporal..`, or if deprecated legacy `agents/*`/`services/*` classes are registered as Spring beans.

### Requirements Management & Phase A (`EAF-EPIC-02`)
- **`EAF-US-004`** *(Priority: P1 | Status: `DONE` | Domain: Strategy)*  
  **Eliminate stale `app/...` and nonexistent file paths across root and `x_bank-core/` Markdown docs.**  
  *Acceptance Criteria:* Every local file path in `README.md` and `*_v3.md` maps either to a verified file under `src/main/java/com/xbank/harness/...`, `infrastructure/k8s/`, or is explicitly labeled `Planned` / `Target-State`.
- **`EAF-US-005`** *(Priority: P1 | Status: `DONE` | Domain: Business / Application)*  
  **Add JSON Schema validation for `RequirementOrchestratorActivitiesImpl` (`List<TaskDTO>`).**  
  *Acceptance Criteria:* Malformed, non-array, empty, or blank-field LLM PRD decomposition outputs fail deterministically via Jackson `ObjectMapper` validation before entering `OpenFinanceWorkflowImpl` loop execution (`RequirementOrchestratorActivitiesImplTest`: 5/5 passing).
- **`EAF-US-006`** *(Priority: P1 | Status: `DONE` | Domain: Governance)*  
  **Publish TOGAF 10 ADM Cycle diagram and review document.**  
  *Acceptance Criteria:* `x_bank-core/togaf_adm_cycle_v3.puml` passes `plantuml -checkonly` and renders to `.svg` and `.png`; embedded in [`docs/togaf_adm_cycle_review_v3.md`](docs/togaf_adm_cycle_review_v3.md) and [`x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md).

### Phase B: Business Architecture (`EAF-EPIC-03`)
- **`EAF-US-007`** *(Priority: P2 | Status: `READY` | Domain: Business)*  
  **Align `IngestionService` BIAN domain classifier with Consumer Account and Card Authorization service domains.**  
  *Acceptance Criteria:* Typed BIAN domain enum replaces substring matching; unit tests validate BIAN mappings for Account Balance, Card Auth, and Open Finance Consent flows.
- **`EAF-US-008`** *(Priority: P2 | Status: `DONE` | Domain: Business / Application)*  
  **Define hexagonal outbound ports for `JiraConnector`, `ConfluenceConnector`, `AlfabetClient`, and Jama traceability.**  
  *Acceptance Criteria:* Outbound connectors sit behind domain ports (`IssueTrackerPort`, `DocumentationPort`, `CmdbPort`, `TraceabilityPort`) with `local`/`test` profile mock adapters and non-local REST adapters (`OutboundPortsAndAdaptersTest`).
- **`EAF-US-009`** *(Priority: P1 | Status: `DONE` | Domain: Governance)*  
  **Fix Markdown table formatting in Strategic Decision Helper (`8.4.3`) in `8_togaf_agile_radar_and_enterprise_governance_v3.md`.**  
  *Acceptance Criteria:* Build-vs-Buy weighted matrix renders as a valid GitHub-flavored Markdown table.

### Phase C: Data Architecture (`EAF-EPIC-04`)
- **`EAF-US-010`** *(Priority: P0 | Status: `DONE` | Domain: Data / Security)*  
  **Encrypt persisted session context at rest in `PersistentMemoryManager` via `MemoryEncryptionCodec` (AES-256-GCM).**  
  *Acceptance Criteria:* Persisted session files are AES-256-GCM encrypted with `ENC:v1:` prefix using `XBANK_MEMORY_ENCRYPTION_KEY` (or deterministic dev key when unspecified), plaintext never touches disk, and corrupted/tampered ciphertext fails closed (`MemoryEncryptionCodecTest`: 5/5, `PersistentMemoryManagerTest`: 5/5).
- **`EAF-US-011`** *(Priority: P1 | Status: `DONE` | Domain: Security / Data)*  
  **Extend `PiiMaskerFilter` and `LogSanitizer` with UAE Emirates IDs, Customer IDs, and labeled 64-char hex card tokens.**  
  *Acceptance Criteria:* Unit tests prove raw Emirates IDs (`784-YYYY-NNNNNNN-C`), customer IDs (`CUST-*`), labeled 64-char hex card tokens, UAE IBANs, emails, phones, and PANs cannot appear in `PiiMaskerFilter`, `LogSanitizer`, or `PersistentMemoryManager` outputs (`PiiMaskerFilterTest`: 4/4, `LogSanitizerTest`: 2/2).
- **`EAF-US-012`** *(Priority: P2 | Status: `DONE` | Domain: Data)*  
  **Replace fixed mock vector string in `VectorRuleAdapter` with configurable embedding port and real `pgvector` similarity queries.**  
  *Acceptance Criteria:* `EmbeddingPort` + 1536-dimensional `EmbeddingVector` + `LocalDeterministicEmbeddingAdapter` (`@Profile({"local", "test"})`) + `RestEmbeddingAdapter` (`@Profile("!local & !test")`) and `RegulatoryRuleEntity` `PGvector` mapping drive `VectorRuleAdapter` (`FlywayPgVectorAndTypedContractsTest`).
- **`EAF-US-013`** *(Priority: P2 | Status: `DONE` | Domain: Data)*  
  **Create Flyway migrations (`src/main/resources/db/migration/`) and seed regulatory fixtures (`CBUAE`, `PCI-DSS v4`, `GDPR`, `FAPI2`).**  
  *Acceptance Criteria:* `V1__init_regulatory_rules.sql`, `V2__init_accounts_and_cde_cards.sql`, `V3__init_audit_tra_tables.sql`, and `V4__seed_regulatory_rules.sql` plus `application-openshift.yml` (`ddl-auto: validate`, `flyway.enabled: true`) verified (`FlywayMigrationAndProfileTest`: 2/2).

### Phase C: Application Architecture (`EAF-EPIC-05`)
- **`EAF-US-014`** *(Priority: P1 | Status: `DONE` | Domain: Application)*  
  **Consolidate `OpenFinanceWorkflowImpl`, `RequirementOrchestratorActivitiesImpl`, and `AgentHarnessActivitiesImpl` with Temporal `TestWorkflowEnvironment` tests.**  
  *Acceptance Criteria:* Real Temporal `TestWorkflowEnvironment` integration tests exercise PRD task translation -> `AgentHarnessActivities` execution -> HITL `approveCab(true)` and `approveCab(false)` signals (`OpenFinanceWorkflowImplTest`: 3/3).
- **`EAF-US-015`** *(Priority: P2 | Status: `DONE` | Domain: Application)*  
  **Replace string compliance/topology/quality responses (`PASS_COMPLIANCE`, stdout) with typed domain decision records.**  
  *Acceptance Criteria:* Typed domain contracts (`PrdTaskContract`, `BianMappingContract`, `LldSchemaContract`, `ComplianceDecision`, `TraReport`, `RtmEntryContract`) and `DataArtifactSchemaValidator` + `ComplianceService.evaluateCompliance` verified in CI (`FlywayPgVectorAndTypedContractsTest`).
- **`EAF-US-016`** *(Priority: P2 | Status: `DONE` | Domain: Application)*  
  **Implement FAPI2 Open Finance REST controllers and Jackson DTOs matching [`x_bank-core/lld_document_v3.md`](x_bank-core/lld_document_v3.md).**  
  *Acceptance Criteria:* `AccountBalanceController` (`GET /api/v1/accounts/{accountId}/balance`) and `CardAuthorizationController` (`POST /api/v1/cards/authorize`) with immutable Java records (`AccountBalanceResponse`, `CardAuthorizationRequest`, `CardAuthorizationResponse`) enforce `CdeVerifier` via `@WebMvcTest` slices (`AccountBalanceControllerTest`: 4/4, `CardAuthorizationControllerTest`: 4/4).
- **`EAF-US-017`** *(Priority: P2 | Status: `DONE` | Domain: Application)*  
  **Externalize `AgentConfiguration` (system prompts, allowed tools, permissions) out of hardcoded `OpenFinanceWorkflowImpl` fields.**  
  *Acceptance Criteria:* Agent configs load from YAML/ConfigMap properties keyed by agent ID and task type (`application.yml`, `infrastructure/k8s/01a-agent-configmap.yaml`, `AgentConfigurationProperties`, `ConfigurationManager`, and `AgentHarnessActivities.resolveAgentConfiguration` verified by `ExternalizedAgentConfigurationTest`).

### Phase D: Technology Architecture (`EAF-EPIC-06`)
- **`EAF-US-018`** *(Priority: P0 | Status: `DONE` | Domain: Technology / Security)*  
  **Implement executable `SecurityConfig` and `CdeVerifier` (DPoP proof check, mTLS thumbprint verification, CDE route isolation).**  
  *Acceptance Criteria:* Stateless `SecurityFilterChain` + `CdeVerifier` validate `Authorization: Bearer`, `DPoP` (`typ=dpop+jwt`, `htm`, `htu`, `jti` replay cache, `iat` freshness), `X-Client-Cert-SHA256` mTLS binding, and CDE routes fail-closed (`CdeVerifierTest`: 7/7 plus 8 `@WebMvcTest` security integration assertions).
- **`EAF-US-019`** *(Priority: P2 | Status: `DONE` | Domain: Technology)*  
  **Add missing `redis-headless` and `postgres-headless` Services, liveness/readiness probes, NetworkPolicies, and pinned image tags under [`infrastructure/k8s/`](infrastructure/k8s/00-namespace.yaml).**  
  *Acceptance Criteria:* Added `04a-redis-headless.yaml`, `05a-postgres-headless.yaml`, and `06-network-policy.yaml`; hardened `01-deployment.yaml`, `04-redis-ha.yaml` (`redis:7.2.5-alpine`), and `05-postgres-ha.yaml` (`pgvector/pgvector:pg16`) with liveness/readiness probes and zero `:latest` tags.
- **`EAF-US-020`** *(Priority: P2 | Status: `DONE` | Domain: Technology)*  
  **Add `Dockerfile` and multi-profile Spring configuration (`local`, `test`, `openshift`) matching [`compose.yaml`](compose.yaml).**  
  *Acceptance Criteria:* Multi-stage non-root `Dockerfile` (UID `10001`, Java 21 bytecode / JDK 26 runtime compatible) and `application-openshift.yml` aligned with `01-deployment.yaml`.
- **`EAF-US-025`** *(Priority: P2 | Status: `DONE` | Domain: Technology)*  
  **Upgrade `spring-boot-starter-parent` from `3.2.3` to `4.1.4` (Spring Framework 7) for native Java 25 LTS (`--release 25`, Temurin 25) classfiles.**  
  *Acceptance Criteria:* Native Java 25 bytecode (major version 69) compiles and passes Spring component scanning, full JUnit/ArchUnit/@WebMvcTest suites, JaCoCo >= 85% check, and `spring-boot:repackage` cleanly without ASM version errors (`SpringBoot4Java25UpgradeTest`).

### Phase E & F: Opportunities, Solutions & Migration Planning (`EAF-EPIC-07`)
- **`EAF-US-021`** *(Priority: P2 | Status: `READY` | Domain: Migration)*  
  **Implement Strangler Fig transactional compensation listener over `temporal-intent-events` Kafka topic.**  
  *Acceptance Criteria:* Payment/card auth failures trigger idempotent `[COMPENSATING_ROLLBACK]` -> `[REVERSED]` state transitions without cross-database foreign keys.
- **`EAF-US-022`** *(Priority: P2 | Status: `READY` | Domain: Migration)*  
  **Add `SemanticCacheGate` adapter over Redis (`04-redis-ha.yaml`) ahead of `RestLlmProvider`.**  
  *Acceptance Criteria:* Cache HIT bypasses `RestLlmProvider` HTTP invocation with configurable similarity threshold and TTL.

### Phase G & H: Governance & Change Management (`EAF-EPIC-08`)
- **`EAF-US-023`** *(Priority: P3 | Status: `DONE` | Domain: Governance)*  
  **Implement `QualityGates`, `TriangleValidator`, `DebtCalculator`, and deterministic `TraReport` JSON artifact generation.**  
  *Acceptance Criteria:* Blocking compliance & RTM drift gate (`QualityGates`), Technical Debt Index `sum(complexity * riskWeight)` (`DebtCalculator`), and structured `TraReport` (`TRA-PCI-*` / `TRA-CBUAE-*`) verified (`QualityGatesTest`: 4/4, `DebtCalculatorTest`: 4/4, `TriangleValidatorTest`: 3/3).
- **`EAF-US-024`** *(Priority: P3 | Status: `DONE` | Domain: Governance)*  
  **Automate CI checks for Markdown relative links, PlantUML SVG/PNG synchronization, and anonymized DORA/token telemetry.**  
  *Acceptance Criteria:* `.github/workflows/ci.yml` runs `scripts/ci-governance-checks.py` (`--check-markdown`, `--check-puml-sync`, `--emit-telemetry-check`), `scripts/validate-diagrams.sh`, and `CiGovernanceArtifactValidator` (`CiGovernanceArtifactValidatorTest`), failing closed on any broken `.md` link, out-of-sync `.puml` render (`x_bank-core/puml-sync.sha256`), or unmasked telemetry PII.
- **`EAF-US-026`** *(Priority: P0 | Status: `DONE` | Domain: Governance / Agent Orchestration)*  
  **Enforce runtime `ContextProfile` and `ContextEvidencePack` gates (`ECA-E2E-001`..`ECA-E2E-005`) and reconcile GitHub issue #1 (`GH#1`).**  
  *Acceptance Criteria:* `EnterpriseContextGateService` and `AgentHarness.executeGovernedTask` assemble bounded `ContextProfile` records, block denied/prompt-injected/expired/unapproved-HITL context fail-closed before prompt assembly, tool execution, or memory write, enforce complete `ContextEvidencePack` attachment on material `HLD`/`LLD`/`DEVSECOPS`/`DATA`/`SRE`/`CAB`/`RELEASE` artifacts, and `EcaIssueReconciler` produces a deterministic read-only Product Owner closure proposal for `GH#1` alongside `EAF-US-010` and `EAF-US-018` with zero direct GitHub writes (`RuntimeContextGatesAndIssue1ReconciliationTest`).

---

## GitHub Issue Reconciliation Ledger (Read-Only Product Owner Proposals)

| Source Issue | Related Stories | Verification Suite & Gherkin | Verdict (0 GitHub Writes) |
| :--- | :--- | :--- | :--- |
| `GH#1` (`[P0][ECA] Enforce runtime ContextProfile and ContextEvidencePack gates`) | `EAF-US-010` (`DONE`), `EAF-US-018` (`DONE`), `EAF-US-026` (`DONE`) | [`features/backlog/xbf_19.feature`](features/backlog/xbf_19.feature), [`RuntimeContextGatesAndIssue1ReconciliationTest.java`](src/test/java/com/xbank/harness/context/RuntimeContextGatesAndIssue1ReconciliationTest.java) (`ECA-E2E-001`..`ECA-E2E-005`) | `RECOMMEND_CLOSE_TO_PO` — All runtime `ContextProfile`, HITL, and `ContextEvidencePack` gates are enforced and verified in CI; Product Owner may close GitHub issue #1 with linked evidence. |
| `GH#2` (`[P2][Data] Add Flyway migrations, governed schema baseline, and typed domain contracts`) | `EAF-US-012` (`DONE`), `EAF-US-013` (`DONE`), `EAF-US-015` (`DONE`) | [`features/backlog/xbf_22.feature`](features/backlog/xbf_22.feature), [`FlywayPgVectorAndTypedContractsTest.java`](src/test/java/com/xbank/harness/data/FlywayPgVectorAndTypedContractsTest.java) | `RECOMMEND_CLOSE_TO_PO` — Flyway migrations `V1`..`V4`, non-local `ddl-auto: validate` + mock-adapter guard, 1536-dim `pgvector` `EmbeddingPort`, and typed PRD/BIAN/LLD/Compliance/TRA/RTM domain contracts are verified in CI; Product Owner may close GitHub issue #2 with linked evidence. |
| `GH#11` (`[P0][Epic] Governed v3 pilot backlog for EA-Agentive-Platform` / `XBF-28`) | Child issues `#1`–`#10` across `G1`–`G4` (3/10 `RECONCILED_DONE`: `#1`/`XBF-19`, `#2`/`XBF-22`, `#7`/`XBF-16`) | [`features/backlog/xbf_28.feature`](features/backlog/xbf_28.feature), [`PilotEpicReconciliationTest.java`](src/test/java/com/xbank/harness/governance/PilotEpicReconciliationTest.java) | `HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN` — Epic `#11` links all 10 child issues to canonical Kaneo cards; `G1` (`#8`/`XBF-18`, `#10`/`XBF-17`) must complete before `G2` expansion proceeds (0 GitHub writes performed). |

### Epic `GH#11` (`XBF-28`) Child Issue Reconciliation Map (G1 -> G4 Delivery Sequence)

| Child Issue | Kaneo Card | Priority | Workstream | Release Gate | Reconciliation Status | Linked Verification / Notes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `GH#1` | `XBF-19` | `P0` | ECA | `G1 Governed Core` | `RECONCILED_DONE` | [`features/backlog/xbf_19.feature`](features/backlog/xbf_19.feature) (PR #32) |
| `GH#10` | `XBF-17` | `P0` | Economy | `G1 Governed Core` | `OPEN` | [`features/backlog/xbf_17.feature`](features/backlog/xbf_17.feature) — blocks G2 progression until metering ledger persistence closes |
| `GH#8` | `XBF-18` | `P0` | Security | `G1 Governed Core` | `OPEN` | Blocks G2 progression until security hardening reconciliation closes |
| `GH#6` | `XBF-26` | `P1` | Runtime | `G2 Bounded Pilot` | `OPEN` | Gated behind `G1 Governed Core` completion |
| `GH#4` | `XBF-24` | `P1` | Platform | `G2 Bounded Pilot` | `OPEN` | Gated behind `G1 Governed Core` completion |
| `GH#7` | `XBF-16` | `P1` | Docs/CI | `G2 Bounded Pilot` | `RECONCILED_DONE` | [`features/backlog/xbf_16.feature`](features/backlog/xbf_16.feature) (PR #31; duplicate issue linked to `XBF-16`, no duplicate card created) |
| `GH#2` | `XBF-22` | `P2` | Data | `G3 Controlled Scale` | `RECONCILED_DONE` | [`features/backlog/xbf_22.feature`](features/backlog/xbf_22.feature) (PR #35) |
| `GH#9` | `XBF-27` | `P2` | Integrations | `G3 Controlled Scale` | `OPEN` | Outbound ports in [`features/backlog/xbf_10.feature`](features/backlog/xbf_10.feature) (PR #29); full adapter reconciliation pending |
| `GH#3` | `XBF-23` | `P2` | Quality | `G3 Controlled Scale` | `OPEN` | CI maturity & Testcontainers expansion |
| `GH#5` | `XBF-25` | `P3` | Governance | `G4 Industrial Adoption` | `OPEN` | Executive TRA, DORA, Tech Radar, debt & CAB audit artifacts |
