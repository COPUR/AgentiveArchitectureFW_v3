# Product Backlog — AgentiveArchitectureFW_v3 (TOGAF 10 ADM Aligned)

**Source Review:** [TOGAF 10 ADM Cycle Review](docs/togaf_adm_cycle_review_v3.md)  
**Action Checklist:** [TODO.md](TODO.md)  
**Baseline:** Java 26 JVM Runtime (Java 21 bytecode target under Spring Boot `3.2.3`) + Temporal SDK `1.22.3` + ByteBuddy `1.17.5` + JaCoCo `0.8.15`

---

## Epics Overview

| Epic ID | TOGAF ADM Phase | BDAT Domain | Priority | Status | Title |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `EAF-EPIC-01` | Preliminary Phase | Governance / Tech | P0 | `DONE` | Build Baseline, Java 26 Alignment, Artifact Guardrails & ADR Completion |
| `EAF-EPIC-02` | Requirements Mgmt & Phase A | Strategy / Business | P1 | `IN_PROGRESS` | Architecture Vision, Documentation Truth & PRD Schema Contracts |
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
- **`EAF-US-005`** *(Priority: P1 | Status: `READY` | Domain: Business / Application)*  
  **Add JSON Schema validation for `RequirementOrchestratorActivitiesImpl` (`List<TaskDTO>`).**  
  *Acceptance Criteria:* Malformed LLM PRD decomposition outputs fail deterministically before entering `OpenFinanceWorkflowImpl` loop execution; unit tests cover invalid and empty payloads.
- **`EAF-US-006`** *(Priority: P1 | Status: `DONE` | Domain: Governance)*  
  **Publish TOGAF 10 ADM Cycle diagram and review document.**  
  *Acceptance Criteria:* `x_bank-core/togaf_adm_cycle_v3.puml` passes `plantuml -checkonly` and renders to `.svg` and `.png`; embedded in [`docs/togaf_adm_cycle_review_v3.md`](docs/togaf_adm_cycle_review_v3.md) and [`x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md).

### Phase B: Business Architecture (`EAF-EPIC-03`)
- **`EAF-US-007`** *(Priority: P2 | Status: `READY` | Domain: Business)*  
  **Align `IngestionService` BIAN domain classifier with Consumer Account and Card Authorization service domains.**  
  *Acceptance Criteria:* Typed BIAN domain enum replaces substring matching; unit tests validate BIAN mappings for Account Balance, Card Auth, and Open Finance Consent flows.
- **`EAF-US-008`** *(Priority: P2 | Status: `READY` | Domain: Business / Application)*  
  **Define hexagonal outbound ports for `JiraConnector`, `ConfluenceConnector`, `AlfabetClient`, and Jama traceability.**  
  *Acceptance Criteria:* Outbound connectors sit behind domain ports (`IssueTrackerPort`, `DocumentationPort`, `CmdbPort`) with `local` profile mock adapters and non-local REST adapters.
- **`EAF-US-009`** *(Priority: P1 | Status: `DONE` | Domain: Governance)*  
  **Fix Markdown table formatting in Strategic Decision Helper (`8.4.3`) in `8_togaf_agile_radar_and_enterprise_governance_v3.md`.**  
  *Acceptance Criteria:* Build-vs-Buy weighted matrix renders as a valid GitHub-flavored Markdown table.

### Phase C: Data Architecture (`EAF-EPIC-04`)
- **`EAF-US-010`** *(Priority: P0 | Status: `IN_PROGRESS` | Domain: Data / Security)*  
  **Encrypt persisted session context at rest or migrate `PersistentMemoryManager` to a governed encrypted store.**  
  *Acceptance Criteria:* Local/PVC session context is envelope-encrypted before disk write or stored in encrypted PostgreSQL/Redis backing store; plaintext secrets/PII never touch disk even after trust-score pass.
- **`EAF-US-011`** *(Priority: P1 | Status: `IN_PROGRESS` | Domain: Security / Data)*  
  **Extend `PiiMaskerFilter` and `LogSanitizer` with UAE Customer IDs, tokenized PAN formats, and runtime logging appender binding.**  
  *Acceptance Criteria:* Unit tests prove raw Emirate IDs, UAE IBANs, emails, phones, and PANs cannot appear in `LogSanitizer` output or `PersistentMemoryManager` files.
- **`EAF-US-012`** *(Priority: P2 | Status: `READY` | Domain: Data)*  
  **Replace fixed mock vector string in `VectorRuleAdapter` with configurable embedding port and real `pgvector` similarity queries.**  
  *Acceptance Criteria:* `RegulatoryRuleRepository` queries PostgreSQL `pgvector` via cosine distance (`<=>`) in integration profile while keeping deterministic fake in unit tests.
- **`EAF-US-013`** *(Priority: P2 | Status: `READY` | Domain: Data)*  
  **Create Flyway migrations (`src/main/resources/db/migration/`) and seed regulatory fixtures (`CBUAE`, `PCI-DSS v4`, `GDPR`, `FAPI2`).**  
  *Acceptance Criteria:* `V1__init_regulatory_rules.sql`, `V2__init_accounts_and_cde_cards.sql`, and `V3__init_audit_tra_tables.sql` execute cleanly; `spring.jpa.hibernate.ddl-auto` is set to `validate` outside `local`/`test`.

### Phase C: Application Architecture (`EAF-EPIC-05`)
- **`EAF-US-014`** *(Priority: P1 | Status: `IN_PROGRESS` | Domain: Application)*  
  **Consolidate `OpenFinanceWorkflowImpl`, `RequirementOrchestratorActivitiesImpl`, and `AgentHarnessActivitiesImpl` with Temporal `TestWorkflowEnvironment` tests.**  
  *Acceptance Criteria:* Integration test exercises full task decomposition -> `AgentHarness` execution -> HITL `approveCab(true/false)` signal handling using Temporal test server.
- **`EAF-US-015`** *(Priority: P2 | Status: `READY` | Domain: Application)*  
  **Replace string compliance/topology/quality responses (`PASS_COMPLIANCE`, stdout) with typed domain decision records.**  
  *Acceptance Criteria:* `ComplianceDecision`, `TopologySnapshot`, and `QualityAuditResult` value records drive workflow branching instead of string contains checks.
- **`EAF-US-016`** *(Priority: P2 | Status: `READY` | Domain: Application)*  
  **Implement FAPI2 Open Finance REST controllers and Jackson DTOs matching [`x_bank-core/lld_document_v3.md`](x_bank-core/lld_document_v3.md).**  
  *Acceptance Criteria:* `GET /api/v1/accounts/{accountId}/balance` and `POST /api/v1/cards/authorize` validate `Authorization`, `DPoP`, and `X-Client-Cert-SHA256` headers via `@WebMvcTest` slices.
- **`EAF-US-017`** *(Priority: P2 | Status: `READY` | Domain: Application)*  
  **Externalize `AgentConfiguration` (system prompts, allowed tools, permissions) out of hardcoded `OpenFinanceWorkflowImpl` fields.**  
  *Acceptance Criteria:* Agent configs load from YAML/ConfigMap properties keyed by agent ID and task type.

### Phase D: Technology Architecture (`EAF-EPIC-06`)
- **`EAF-US-018`** *(Priority: P0 | Status: `READY` | Domain: Technology / Security)*  
  **Implement executable `SecurityConfig` and `CdeVerifier` (DPoP proof check, mTLS thumbprint verification, CDE route isolation).**  
  *Acceptance Criteria:* Missing/mismatched `DPoP` or `X-Client-Cert-SHA256` headers return HTTP `401`/`403` fail-closed in `SecurityConfig` & `CdeVerifier` tests.
- **`EAF-US-019`** *(Priority: P2 | Status: `READY` | Domain: Technology)*  
  **Add missing `redis-headless` and `postgres-headless` Services, liveness/readiness probes, NetworkPolicies, and pinned image digests under [`infrastructure/k8s/`](infrastructure/k8s/00-namespace.yaml).**  
  *Acceptance Criteria:* All Kubernetes manifests pass `kubectl`/`kubeconform` static validation with zero `:latest` image tags and zero plaintext credentials.
- **`EAF-US-020`** *(Priority: P2 | Status: `READY` | Domain: Technology)*  
  **Add `Dockerfile` and multi-profile Spring configuration (`local`, `test`, `openshift`) matching [`compose.yaml`](compose.yaml).**  
  *Acceptance Criteria:* Container build produces a non-root Java 26 runtime image aligned with `01-deployment.yaml`.
- **`EAF-US-025`** *(Priority: P2 | Status: `READY` | Domain: Technology)*  
  **Upgrade `spring-boot-starter-parent` from `3.2.3` to `4.1.x` (Spring Framework 7) for native `--release 26` classfiles.**  
  *Acceptance Criteria:* Native Java 26 bytecode compiles and passes Spring component scanning and `spring-boot:repackage` cleanly without ASM version errors.

### Phase E & F: Opportunities, Solutions & Migration Planning (`EAF-EPIC-07`)
- **`EAF-US-021`** *(Priority: P2 | Status: `READY` | Domain: Migration)*  
  **Implement Strangler Fig transactional compensation listener over `temporal-intent-events` Kafka topic.**  
  *Acceptance Criteria:* Payment/card auth failures trigger idempotent `[COMPENSATING_ROLLBACK]` -> `[REVERSED]` state transitions without cross-database foreign keys.
- **`EAF-US-022`** *(Priority: P2 | Status: `READY` | Domain: Migration)*  
  **Add `SemanticCacheGate` adapter over Redis (`04-redis-ha.yaml`) ahead of `RestLlmProvider`.**  
  *Acceptance Criteria:* Cache HIT bypasses `RestLlmProvider` HTTP invocation with configurable similarity threshold and TTL.

### Phase G & H: Governance & Change Management (`EAF-EPIC-08`)
- **`EAF-US-023`** *(Priority: P3 | Status: `READY` | Domain: Governance)*  
  **Implement `QualityGates`, `TriangleValidator`, `DebtCalculator`, and deterministic TRA JSON/PDF artifact generation.**  
  *Acceptance Criteria:* Drift between PRD specs, OpenAPI/REST routes, and deployment metadata blocks pipeline promotion and emits a structured TRA report (`TRA-PCI-*` / `TRA-CBUAE-*`).
- **`EAF-US-024`** *(Priority: P3 | Status: `READY` | Domain: Governance)*  
  **Automate CI checks for Markdown relative links, PlantUML SVG/PNG synchronization, and anonymized DORA/token telemetry.**  
  *Acceptance Criteria:* `.github/workflows/ci.yml` fails if any `.md` link is broken or `.puml` renders are out of sync.
