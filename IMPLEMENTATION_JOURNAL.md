# Implementation Journal and Change Log

This file is the running implementation record for the RedBank Agentive Architecture Framework v3 workstream. It tracks completed changes, validation commands, and the next TODOs so the refactor history stays auditable.

## 2026-07-02

### Change Set: v3 Nomenclature and Build Baseline

Status: Done

- Renamed Markdown, PlantUML, and rendered diagram artifacts to v3 nomenclature.
- Updated README and x_bank-core document links to point at v3 diagram names.
- Removed obsolete unversioned C4 render outputs that could carry stale metadata.
- Regenerated PlantUML PNG/SVG artifacts from the v3 sources.
- Stabilized the Java baseline on Java 21 LTS.
- Added Maven Enforcer guardrails for the Java baseline.
- Configured Mockito test behavior for the supported local setup.
- Registered the managed-harness Temporal workflow and activity implementations.

Validation:

- `plantuml -checkonly x_bank-core/*.puml`
- `mvn test -q`
- `mvn -q -DskipTests package`

### Change Set: P0 Security and Memory Hardening

Status: Done

- Added executable masking in `PiiMaskerFilter` for email, UAE mobile, UAE IBAN, and PAN-like values.
- Added `LogSanitizer` as a reusable wrapper around the masking filter.
- Updated `PersistentMemoryManager` to mask context before persistence.
- Updated `PersistentMemoryManager` to sanitize session IDs before resolving files.
- Externalized Spring datasource and Redis password values through environment variables.
- Changed Kubernetes deployment and PostgreSQL StatefulSet manifests to use the `postgres-credentials` Secret reference.
- Removed the fallback LLM endpoint/API key from `RestLlmProvider`.
- Added tests for PII/CHD masking and safe memory session file resolution.

Validation:

- `mvn test -q`
- `mvn -q -DskipTests package`

### Change Set: Runtime Guardrails, Trust Scoring, and CI Validation

Status: Done

- Added `RequiredRuntimeConfigValidator` to fail startup outside `local` and `test` profiles when required datasource or LLM provider configuration is missing.
- Added tests for required runtime configuration validation.
- Added `MemoryTrustScorer` to block obvious prompt-injection directives, secret material, private-key blocks, and credential exfiltration prompts before long-term memory writes.
- Updated `PersistentMemoryManager` to persist a safe blocked-write marker instead of raw low-trust content.
- Added tests proving low-trust memory content is blocked before persistence.
- Added GitHub Actions CI for Maven tests, packaging, and PlantUML validation.
- Added `scripts/validate-diagrams.sh` for local diagram checks.
- Added `compose.yaml` for local PostgreSQL/pgvector, Redis, and Kafka-compatible Redpanda dependencies.
- Updated README local startup commands to use `docker compose` and the `local` profile.
- Updated `KafkaConfig` to use Spring configuration instead of hard-coded bootstrap values.
- Made `IntentListener` start `OpenFinanceWorkflow` instead of the legacy `CognitiveWorkflow`.
- Updated `TemporalConfig` so the worker registers `OpenFinanceWorkflowImpl` as the active workflow implementation.
- Quarantined legacy agent/service classes that expose unsupported methods by removing Spring service registration and marking them deprecated.
- Added a regression test to keep unsupported legacy classes out of Spring service registration.

Validation:

- `mvn test -q`
- `mvn -q -DskipTests package`
- `bash scripts/validate-diagrams.sh`
- v3 nomenclature sweep
- hardcoded-secret sweep

## Active TODOs

Priority 0:

- Add memory encryption or replace local file persistence with the planned governed memory store.

Priority 1:

- Mark documentation sections as implemented, planned, or target-state.

Priority 2:

- Add Flyway migrations for the governed schema baseline.
- Replace mock topology/compliance behavior with adapter ports and typed domain results.
- Add tests for CDE routing, mTLS certificate hash checks, DPoP, and compliance hard stops.
- Add REST controllers and DTOs for the documented account/card endpoints.

Priority 3:

- Generate TRA artifacts from compliance outcomes.
- Implement DORA aggregation and Tech Radar/debt backlog generation.
- Add CAB identity audit trail.

## 2026-11-18

### Change Set: TOGAF 10 ADM Cycle Review, Java 26 Alignment & Docs/PUML Sync

Status: Done

- Aligned `pom.xml` for **Java 26 JVM runtime** (Java 21 LTS bytecode target under Spring Boot 3.2.3 ASM limits) with ByteBuddy `1.17.5` and JaCoCo `0.8.15`, verified with `mvn clean test` and `mvn -DskipTests package`.
- Appended comprehensive compile/runtime artifact guardrails to `.gitignore`.
- Created [`docs/togaf_adm_cycle_review_v3.md`](docs/togaf_adm_cycle_review_v3.md), [`BACKLOG.md`](BACKLOG.md), and [`TODO.md`](TODO.md) organized across TOGAF ADM Phases Preliminary through H.
- Reconciled stale `app/...` and nonexistent file paths across `README.md`, `business_architecture_v3.md`, `data_architecture_v3.md`, `application_architecture_v3.md`, `technology_architecture_v3.md`, and `strategy_and_governance_v3.md`.
- Completed `ADR-004` and added `ADR-005` / `ADR-006` in `x_bank-core/2_strategic_decisions_v3.md`; repaired table formatting in `x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`.
- Updated `x_bank-core/c4_container_v3.puml`, `x_bank-core/c4_component_v3.puml`, and `x_bank-core/deployment_managed_harness_v3.puml`; created `x_bank-core/togaf_adm_cycle_v3.puml` and regenerated all SVG/PNG diagrams.

Validation:

- `mvn test -q`
- `bash scripts/validate-diagrams.sh`
- Markdown local link check across all `.md` files
- `check-no-build-artifacts.sh`


## 2026-11-29

### Change Set: P0–P3 Backlog Implementation (Encrypted Memory, FAPI2/CDE Security, Temporal Integration, Flyway, Open Finance APIs, K8s Hardening & Governance Gates)

Status: Done

- **`EAF-US-010` (P0 — Encrypted Memory at Rest):** Added `MemoryEncryptionCodec` (AES-256-GCM, `ENC:v1:` prefix, `XBANK_MEMORY_ENCRYPTION_KEY` Base64 key or deterministic dev key, fail-closed tamper rejection) and updated `PersistentMemoryManager` to encrypt all persisted session files at rest (`MemoryEncryptionCodecTest`: 5/5, `PersistentMemoryManagerTest`: 5/5).
- **`EAF-US-018` (P0 — `CdeVerifier` & `SecurityConfig`):** Implemented executable FAPI2 `CdeVerifier` (`Authorization: Bearer`, `DPoP` JWT `typ=dpop+jwt`/`alg`/`htm`/`htu`/`jti` replay protection/`iat` freshness, `X-Client-Cert-SHA256` mTLS thumbprint & `cnf.x5t#S256` binding, CDE route enforcement) and stateless Spring Security `SecurityFilterChain` in `SecurityConfig` (`CdeVerifierTest`: 7/7).
- **`EAF-US-005` & `EAF-US-014` (P1 — PRD JSON Validation & Temporal Integration):** Added strict Jackson `ObjectMapper` array/`TaskDTO` field validation in `RequirementOrchestratorActivitiesImpl` (`RequirementOrchestratorActivitiesImplTest`: 5/5) and real Temporal `TestWorkflowEnvironment` integration tests in `OpenFinanceWorkflowImplTest` covering PRD translation, `AgentHarnessActivities`, and `approveCab(true/false)` signals (3/3).
- **`EAF-US-011` (P1 — Extended PII Masking & Log Sanitization):** Extended `PiiMaskerFilter` to mask UAE Emirates IDs (`784-YYYY-NNNNNNN-C`), customer IDs (`CUST-*`), and labeled 64-char hex card tokens; added `LogSanitizer.sanitizeSingleLine` CRLF neutralization (`PiiMaskerFilterTest`: 4/4, `LogSanitizerTest`: 2/2).
- **`EAF-US-013` (P2 — Flyway Migrations & OpenShift Profile):** Added `V1__init_regulatory_rules.sql`, `V2__init_accounts_and_cde_cards.sql` (isolated without cross-table FKs), `V3__init_audit_tra_tables.sql`, `V4__seed_regulatory_rules.sql`, and `src/main/resources/application-openshift.yml` (`ddl-auto: validate`, `flyway.enabled: true`) (`FlywayMigrationAndProfileTest`: 2/2).
- **`EAF-US-016` (P2 — Open Finance FAPI2 REST Controllers & DTOs):** Added `AccountBalanceController` (`GET /api/v1/accounts/{accountId}/balance`), `CardAuthorizationController` (`POST /api/v1/cards/authorize`), `HealthController` (`/health/live`, `/health/ready`), and immutable Java records (`AccountBalanceResponse`, `CardAuthorizationRequest`, `CardAuthorizationResponse`) verified with `@WebMvcTest` + `SecurityConfig` + `CdeVerifier` (`AccountBalanceControllerTest`: 4/4, `CardAuthorizationControllerTest`: 4/4).
- **`EAF-US-019` & `EAF-US-020` (P2 — K8s Hardening & Non-Root Dockerfile):** Added `infrastructure/k8s/04a-redis-headless.yaml`, `05a-postgres-headless.yaml`, and `06-network-policy.yaml`; added liveness/readiness probes, pinned image tags (`xbank/harness:1.0.0-SNAPSHOT`, `redis:7.2.5-alpine`, `pgvector/pgvector:pg16`), and security contexts in `01-deployment.yaml`, `04-redis-ha.yaml`, and `05-postgres-ha.yaml`; added non-root multi-stage `Dockerfile`.
- **`EAF-US-023` (P3 — Governance Gates, Debt Calculator & TRA Export):** Implemented blocking compliance & RTM drift gate in `QualityGates`, Technical Debt Index `sum(complexity * riskWeight)` in `DebtCalculator`, and deterministic JSON `TraReport` builder (`QualityGatesTest`: 4/4, `DebtCalculatorTest`: 4/4, `TriangleValidatorTest`: 3/3).

Validation:

- `mvn clean test` — **80 tests run, 0 failures, 0 errors, 0 skipped** across 27 test classes (JaCoCo `0.8.15` report generated across 77 classes)
- `mvn -DskipTests package` — Spring Boot fat JAR repackaged cleanly
- `bash scripts/validate-diagrams.sh` — all PlantUML diagrams valid
- Markdown local relative link check across all `.md` files — zero broken links
- `mvn clean` — zero `target/` artifacts left in workspace
