# TODO Checklist — AgentiveArchitectureFW_v3

**Backlog Reference:** [BACKLOG.md](BACKLOG.md) | **ADM Review:** [docs/togaf_adm_cycle_review_v3.md](docs/togaf_adm_cycle_review_v3.md)

---

## P0 — Build, Toolchain & Security Baseline

- [x] Validate Maven toolchain on Java 26 JVM runtime (`<java.version>21</java.version>` bytecode target for Spring Boot 3.2.3 ASM compatibility), add `<byte-buddy.version>1.17.5</byte-buddy.version>`, and add `jacoco-maven-plugin` `0.8.15`.
- [x] Add comprehensive compile and runtime artifact guardrails block to `.gitignore`.
- [x] Enforce fail-closed required runtime config validation outside `local`/`test` profiles (`RequiredRuntimeConfigValidator`).
- [x] Enforce session-ID path traversal sanitization, PII regex masking, and low-trust memory write blocking in `PersistentMemoryManager`.
- [x] Encrypt `PersistentMemoryManager` session files at rest with AES-256-GCM via `MemoryEncryptionCodec` (`ENC:v1:` prefix, tamper fail-closed) (`EAF-US-010` — `MemoryEncryptionCodecTest`: 5/5, `PersistentMemoryManagerTest`: 5/5).
- [x] Implement executable `SecurityConfig` and `CdeVerifier` checks for FAPI2 DPoP (`typ=dpop+jwt`, `htm`, `htu`, `jti` replay, `iat` freshness), mTLS certificate SHA-256 thumbprints, and CDE ingress isolation (`EAF-US-018` — `CdeVerifierTest`: 7/7).

## P1 — Runtime Consolidation & Documentation Truth

- [x] Quarantine legacy unsupported `agents/*` and `services/*` classes from Spring component scanning (`LegacyAgentQuarantineTest`).
- [x] Fix stale `app/...` and nonexistent file references across `README.md`, `business_architecture_v3.md`, `data_architecture_v3.md`, `application_architecture_v3.md`, `technology_architecture_v3.md`, and `strategy_and_governance_v3.md`.
- [x] Complete `ADR-004` and add `ADR-005` / `ADR-006` in `x_bank-core/2_strategic_decisions_v3.md`.
- [x] Repair the Build-vs-Buy table in `x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md` (`8.4.3`).
- [x] Create TOGAF 10 ADM Cycle review (`docs/togaf_adm_cycle_review_v3.md`), `BACKLOG.md`, `TODO.md`, and `x_bank-core/togaf_adm_cycle_v3.puml` + `.svg`/`.png`.
- [x] Add Jackson JSON array/field validation for `RequirementOrchestratorActivitiesImpl` PRD task outputs (`EAF-US-005` — `RequirementOrchestratorActivitiesImplTest`: 5/5).
- [x] Add Temporal `TestWorkflowEnvironment` integration tests for `OpenFinanceWorkflowImpl` HITL `approveCab(true/false)` signal/resume (`EAF-US-014` — `OpenFinanceWorkflowImplTest`: 3/3).
- [x] Extend `PiiMaskerFilter` and `LogSanitizer` for UAE Emirates IDs, customer IDs, labeled 64-char hex card tokens, and single-line CRLF sanitization (`EAF-US-011` — `PiiMaskerFilterTest`: 4/4, `LogSanitizerTest`: 2/2).

## P2 — Data Migrations, Typed Domain Ports & REST APIs

- [x] Create Flyway migrations (`V1`–`V4`) under `src/main/resources/db/migration/` for `regulatory_rules`, accounts, CDE cards, TRA/CAB audit logs, and regulatory seeds; add `application-openshift.yml` with `ddl-auto: validate` and `flyway.enabled: true` (`EAF-US-013` — `FlywayMigrationAndProfileTest`: 2/2).
- [ ] Replace fixed mock vector embedding in `VectorRuleAdapter` with an embedding port and `pgvector` similarity query (`EAF-US-012`).
- [x] Add REST controllers (`AccountBalanceController`, `CardAuthorizationController`, `HealthController`) and FAPI2 DTO records for `GET /api/v1/accounts/{accountId}/balance` and `POST /api/v1/cards/authorize` (`EAF-US-016` — `AccountBalanceControllerTest`: 4/4, `CardAuthorizationControllerTest`: 4/4).
- [ ] Extract `AgentConfiguration` out of hardcoded `OpenFinanceWorkflowImpl` into profile-backed configuration (`EAF-US-017`).
- [ ] Replace mock/string return values in `ComplianceService`, `TopologyService`, and `QualityService` with typed domain records and outbound ports (`EAF-US-008`, `EAF-US-015`).
- [x] Add missing `redis-headless` / `postgres-headless` Services (`04a`, `05a`), liveness/readiness probes, pinned container image versions (`redis:7.2.5-alpine`, `pgvector/pgvector:pg16`), and NetworkPolicies (`06-network-policy.yaml`) under `infrastructure/k8s/` (`EAF-US-019`).
- [x] Add non-root multi-stage `Dockerfile` aligned with Java 21 bytecode / JDK 26 JVM runtime and `01-deployment.yaml` (`EAF-US-020`).
- [ ] Upgrade Spring Boot `3.2.3` -> `4.1.x` for native `--release 26` classfiles and repackaging (`EAF-US-025`).

## P3 — Governance Artifacts, DORA/Tech Radar & Diagram Automation

- [x] Implement `QualityGates`, `TriangleValidatorTest`, `DebtCalculator`, and deterministic `TraReport` JSON artifact export (`EAF-US-023` — `QualityGatesTest`: 4/4, `DebtCalculatorTest`: 4/4, `TriangleValidatorTest`: 3/3).
- [ ] Implement anonymized DORA metric aggregation and Tech Radar drift event emission (`EAF-US-024`).
- [ ] Add ArchUnit architecture boundary checks and Markdown link checks to `.github/workflows/ci.yml` (`EAF-US-003`, `EAF-US-024`).
