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
