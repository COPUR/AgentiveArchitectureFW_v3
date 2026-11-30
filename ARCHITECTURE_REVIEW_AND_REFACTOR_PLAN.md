# X_Bank Agent-Native Architecture Framework Review and Refactor Plan

Date: 2026-07-02

## 1. Scope

This review analyzed the repository as a source artifact. The review explicitly excluded `.class` files and did not use compiled bytecode as evidence.

Reviewed source artifacts:

- 19 Markdown files:
  - `README.md`
  - `application_architecture_v3.md`
  - `business_architecture_v3.md`
  - `data_architecture_v3.md`
  - `strategy_and_governance_v3.md`
  - `technology_architecture_v3.md`
  - `x_bank-core/1_system_codex_v3.md`
  - `x_bank-core/2_strategic_decisions_v3.md`
  - `x_bank-core/3_hld_design_v3.md`
  - `x_bank-core/4_integration_design_v3.md`
  - `x_bank-core/5_possible_outputs_v3.md`
  - `x_bank-core/6_risks_and_tech_debts_v3.md`
  - `x_bank-core/7_requirements_and_traceability_integration_v3.md`
  - `x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`
  - `x_bank-core/X_Bank Agent-FTE-Architect PRD_v3.md`
  - `x_bank-core/agent-native-arch_v3.md`
  - `x_bank-core/ai-native-pillars_v3.md`
  - `x_bank-core/hld_document_v3.md`
  - `x_bank-core/lld_document_v3.md`
- 8 PlantUML files:
  - `x_bank-core/c4_context_v3.puml`
  - `x_bank-core/c4_container_v3.puml`
  - `x_bank-core/c4_component_v3.puml`
  - `x_bank-core/c4_harness_manager_v3.puml`
  - `x_bank-core/deployment_managed_harness_v3.puml`
  - `x_bank-core/sequence_temporal_workflow_v3.puml`
  - `x_bank-core/state_deterministic_fallback_v3.puml`
  - `x_bank-core/swot_analysis.puml`
- Java source under `src/main/java`
- Java tests under `src/test/java`
- Kubernetes manifests under `infrastructure/k8s`
- Maven and Spring configuration in `pom.xml` and `src/main/resources/application.yml`

Generated `.png` and `.svg` diagrams were treated as outputs, not architectural source of truth. They should be regenerated from `.puml` after the PlantUML sources are fixed.

## 2. Executive Assessment

The repository contains a strong target architecture narrative and a useful Spring Boot scaffold for an agent-native banking architecture harness. The documentation covers the intended BDAT/TOGAF model, PRD, HLD, LLD, ADRs, C4 diagrams, Temporal sequence flow, deterministic fallback state machine, SWOT, governance, cost model, and enterprise integrations.

The implementation is not yet production-grade. It is best classified as an architectural prototype or executable scaffold. The core idea is clear: a managed agent harness with dynamic tool selection, Temporal orchestration, Kafka ingress, pgvector-backed compliance memory, and governance/quality gates. However, many controls described as mandatory in the documents are currently placeholders, mocks, or missing entirely.

Verification status after the first refactor pass:

- `mvn -q -DskipTests compile` succeeds.
- `mvn test -q` succeeds.
- `mvn -q -DskipTests package` succeeds.

Highest-priority conclusion: the Java/build baseline has been stabilized on Java 21 LTS. The next priorities are aligning the code with a single runtime architecture, then closing the security, compliance, and diagram correctness gaps because they are core claims of the system.

## 3. What Has Been Done Well

### 3.1 Architecture and Governance Documentation

The documentation suite is broad and coherent at the concept level. It describes:

- A clear architectural equation: `Agent = Model + Managed Harness + Dynamic Tools`.
- The LFI-Sandwich architecture and the separation of prompt engineering, context engineering, and harness engineering.
- Five bounded domains: ingestion, topology, compliance, governance, and quality.
- Financial-sector controls: CBUAE Open Finance, PCI-DSS v4, GDPR, FAPI2, mTLS, DPoP, CDE isolation, and PII masking.
- Enterprise governance: CAB/ARB, Jama traceability, Atlassian lifecycle, Tech Radar, TCO, SWOT, and debt management.
- Runtime concepts: Temporal, Kafka/MSK, Redis, pgvector, local vLLM, gVisor/WasmEdge, and active-active deployment.

The docs are especially useful as target-state architecture and stakeholder communication material.

### 3.2 Diagram Coverage

The PlantUML set covers the right diagram categories:

- System context
- Container architecture
- Compliance component architecture
- Managed harness component architecture
- Temporal workflow sequence
- Deterministic fallback state machine
- Deployment topology
- SWOT mind map

This gives the repository a good base for architecture-as-code once the render defects and naming mismatches are fixed.

### 3.3 Code Scaffold

The source tree already contains several useful foundations:

- Spring Boot entry point in `src/main/java/com/xbank/harness/Application.java`
- Hexagonal-style package split for ingestion, topology, compliance, governance, quality, orchestration, persistence, and core harness code
- A generic `AgentHarness` loop that supports:
  - tool scoping from `AgentConfiguration`
  - iterative model/tool execution
  - lifecycle hooks
  - memory load/save
  - max-iteration termination
- `RestLlmProvider` using an OpenAI-compatible chat-completions style payload
- Tool abstraction via `ToolDefinition`
- Basic tool implementations for Jira, Confluence, Alfabet/CMDB, and vector search
- Temporal workflow interfaces and activity adapters
- Kafka listener for orchestration intents
- Basic pgvector entity/repository adapter
- Kubernetes manifests for app, Redis, PostgreSQL, service, route, and namespace
- Focused unit tests for simple domain services and the harness loop

This is enough to serve as a working refactor base.

## 4. Major Gaps and Risks

### 4.1 Build and Runtime Toolchain Baseline

Evidence:

- `pom.xml` now sets `<java.version>21</java.version>` and compiler `<release>21</release>`.
- Maven Enforcer now constrains the build to the supported Java and Maven baseline.
- Mockito has been configured with the subclass mock maker for this project test setup.
- Spring Boot parent remains `3.2.3`, so future dependency upgrades should preserve Java 21 compatibility unless the full build stack is moved together.

Impact:

- CI now has a clearer baseline.
- Packaging can produce a Spring Boot executable artifact when the required gates pass.
- The remaining risk is dependency drift if future upgrades are made piecemeal.

Refactor direction:

- Keep Java 21 LTS as the supported baseline for this version.
- Upgrade Spring Boot, Maven plugins, Mockito, and Byte Buddy together if the project later adopts a newer JDK baseline.
- Re-run compile, test, and package as mandatory acceptance gates on every refactor.

### 4.2 Documentation Overstates Implementation Completeness

The documentation frequently describes production-grade capabilities as if implemented, but source code is often empty or mocked.

Examples:

- `application_architecture_v3.md` references `app/Application.java`, `app/Entities.java`, `app/evaluation/TriangleValidator.java`, and `app/evaluation/QualityGates.java`; the actual source root is `src/main/java/com/xbank/harness`.
- `business_architecture_v3.md` references `ConfluenceAdapter`, `JiraWebhookAdapter`, and `JiraAdapter`, which do not exist.
- `data_architecture_v3.md` references `data/migrations`, `SeedPgvector.java`, `seed_regulations.sql`, and `SemanticCacheManager`, which do not exist.
- `technology_architecture_v3.md` references `app/Dockerfile` and `docker-compose.yml`, which do not exist.
- `strategy_and_governance_v3.md` references `docs/architecture_codex.md` and `scripts/CmdbCdcListener.java`, which do not exist.
- `README.md` advertises `data/migrations`, `scripts/SeedPgvector.java`, `scripts/CmdbCdcListener.java`, and `docker-compose up -d`, but those artifacts are absent.

Impact:

- New contributors will not know which files are real.
- Architecture review boards may approve a target state that is not actually implemented.
- Automated traceability claims are not reproducible.

Refactor direction:

- Split documents into `implemented`, `planned`, and `target-state` sections.
- Replace stale `app/...` references with actual `src/main/java/com/xbank/harness/...` references.
- Create missing directories/files only when they are part of the next implementation slice.
- Add a docs link checker and artifact inventory check.

### 4.3 PlantUML Sources Baseline

Evidence:

- C4 source names and rendered output names now use the v3 nomenclature.
- `hld_document_v3.md`, `1_system_codex_v3.md`, and `README.md` now point to the v3 C4 assets.
- C4 aliases have been corrected so the PlantUML sources render.
- C4 includes have been switched to local vendored includes.

Impact:

- Diagram generation now works from the checked-in PlantUML sources.
- The remaining gap is to automate the render/check step in CI.

Refactor direction:

- Done: fix undeclared aliases.
- Done: standardize diagram source names and rendered output names.
- Done: vendor the C4 PlantUML includes locally.
- Remaining: add a diagram render check to CI.

### 4.4 Two Runtime Models Exist Side by Side

The codebase currently contains both:

- Legacy five-agent activity classes under `src/main/java/com/xbank/harness/agents`
- A newer managed harness under `src/main/java/com/xbank/harness/core/harness`

The legacy agent classes implement the shared `AgentActivities` interface but most methods throw `UnsupportedOperationException`. The active runtime now routes Kafka intents to `OpenFinanceWorkflow`, and `TemporalConfig` registers `OpenFinanceWorkflowImpl` with `RequirementOrchestratorActivitiesImpl` and `AgentHarnessActivitiesImpl`. The unsupported legacy agent/service classes remain in source for reference but are no longer registered as Spring services.

Impact:

- Runtime behavior is ambiguous.
- Some classes look production-relevant but cannot safely execute.
- The documented managed harness architecture is not the only active code path.

Refactor direction:

- Done: make the managed `AgentHarness` and `OpenFinanceWorkflowImpl` path the primary runtime.
- Done: register `OpenFinanceWorkflowImpl` and its required activities for the v3 flow.
- Done: quarantine unsupported legacy Spring services so they do not compete with the v3 design.
- Use typed domain results instead of string status matching.

### 4.5 Security and Compliance Controls Are Mostly Empty

Evidence:

- `PiiMaskerFilter`, `LogSanitizer`, `CdeVerifier`, `SecurityConfig`, `QualityGates`, `DebtCalculator`, `RulesEngine`, `SlideCompiler`, `ConfluenceIngest`, and `CmdbTopographer` are empty or near-empty shells.
- Done: `application.yml` now reads PostgreSQL and Redis credentials from environment variables.
- Done: `05-postgres-ha.yaml` now reads PostgreSQL credentials from a Kubernetes Secret reference.
- Done: `01-deployment.yaml` now injects application database credentials from the same Kubernetes Secret reference.
- Done: `RestLlmProvider` no longer carries a default endpoint or API key and returns a clear configuration error if either value is missing at invocation time.
- Done: `PersistentMemoryManager` now masks common PII/CHD patterns and sanitizes session IDs before file persistence.
- Remaining: memory persistence still lacks encryption and trust scoring.

Impact:

- The highest-value architecture claims are not enforced.
- PII or regulated context could be written to disk or logs.
- Production deployment would violate the documented security posture.

Refactor direction:

- Continue implementing the security controls before broadening feature work.
- Done: move database credentials to Kubernetes Secret references and environment variables.
- Done: fail startup outside `local` and `test` profiles when required datasource or LLM provider configuration is absent.
- Done: sanitize and constrain memory session IDs.
- Add tests for IBAN, PAN, customer ID, DPoP, mTLS certificate hash, and CDE routing checks.

### 4.6 Domain Logic Is Still a Mock

Evidence:

- `IngestionService` maps BIAN domains by plain string containment and uses domains that do not fully match the docs' Consumer Account/Card Authorization examples.
- `TopologyService` returns hardcoded JSON strings.
- `ComplianceService` checks simple substring markers like `PUBLIC_S3_BUCKET` and `PII_RISK`.
- `GovernanceService` prints to stdout.
- `QualityService` returns a static string.
- `AlfabetClient` always returns a mock topology containing `PUBLIC_S3_BUCKET`.
- `VectorRuleAdapter` uses a fixed mock embedding string.

Impact:

- The code demonstrates intent but does not implement regulated banking workflows.
- String matching will produce false positives/negatives.
- There is no authoritative schema for PRDs, LLDs, TRA reports, or RTMs.

Refactor direction:

- Introduce typed request/result models for each domain.
- Add JSON schema validation for PRD task decomposition and LLD outputs.
- Replace mock adapters with ports and real adapter boundaries.
- Keep deterministic rule checks explicit and testable.

### 4.7 Persistence and Data Architecture Are Incomplete

Evidence:

- No Flyway migration directory exists despite documentation references.
- JPA is configured with `ddl-auto: update`, which is inappropriate for governed schema evolution.
- `RegulatoryRuleEntity.embedding` is mapped as a `String` with `columnDefinition = "vector(1536)"`.
- No seed data exists for CBUAE, PCI-DSS, GDPR, or FAPI2 rules.
- No account/card entities or repositories exist despite LLD schema definitions.

Impact:

- Data structures are not reproducible.
- Compliance vector search is not production-ready.
- Docs cannot be traced to migrations.

Refactor direction:

- Add Flyway migrations for `regulatory_rules`, account service schema, card/CDE schema, and audit/TRA tables.
- Disable `ddl-auto: update` outside local development.
- Use a proper pgvector mapping or explicit JDBC query adapter.
- Seed regulatory rule fixtures for local tests.

### 4.8 Platform Manifests Are Only a Starting Point

Evidence:

- Redis and PostgreSQL StatefulSets reference `redis-headless` and `postgres-headless`, but corresponding headless Service manifests are missing.
- PostgreSQL StatefulSet uses `ankane/pgvector:latest`.
- No liveness/readiness probes are defined.
- No resource policies, network policies, service accounts, config maps, or secrets are defined.
- Route uses edge TLS termination, while docs call for strict mTLS/FAPI2 boundaries.
- Temporal and Kafka/MSK are assumed but not deployed or externally configured in manifests.

Impact:

- The manifests will not fully deploy the described platform.
- Security posture is much weaker than the documentation claims.

Refactor direction:

- Add missing headless Services.
- Pin images.
- Add probes and resource budgets.
- Externalize secrets.
- Add NetworkPolicy and service account boundaries.
- Document which platform dependencies are managed externally.

### 4.9 Test Coverage Is Shallow and Build-Environment Sensitive

Evidence:

- Domain tests cover simple happy/error cases.
- `CognitiveWorkflowImplTest` is effectively `assertTrue(true)`.
- Mockito/toolchain failures have been addressed by the Java 21 baseline and test mock-maker configuration.
- `AgentHarnessTest` now writes memory to a temp directory instead of `data/agent-memory` in the repo.
- No integration tests exist for Temporal workflows, Kafka listener behavior, pgvector queries, security filters, PlantUML rendering, or Kubernetes manifest validation.

Impact:

- Tests do not protect the important workflows.
- Test runs can leave generated workspace artifacts.
- CI cannot yet establish readiness.

Refactor direction:

- Fix the toolchain first.
- Use temporary directories for memory tests.
- Add Temporal `TestWorkflowEnvironment` tests for actual workflows.
- Add Testcontainers or slice tests for PostgreSQL/pgvector and Kafka where appropriate.
- Add docs/diagram validation tests.

## 5. Refactor Plan

### Phase 0: Stabilize the Build

Goal: make the project compile, test, and package reliably on one supported JDK.

Tasks:

1. Done: choose Java 21 LTS as the baseline for this version.
2. Done: update `pom.xml` compiler settings and build guardrails accordingly.
3. Done: add Maven Enforcer rules for Java and Maven versions.
4. Keep Surefire/Failsafe configuration explicit as tests grow.
5. Done: configure Mockito tests for the supported local setup.
6. Keep `mvn clean test` and `mvn package` as mandatory local gates.

Acceptance criteria:

- `mvn clean test` passes.
- `mvn -DskipTests package` passes.
- No test writes untracked artifacts into the repository.

### Phase 1: Repair Documentation and Diagrams

Goal: make architecture-as-code reproducible and honest.

Tasks:

1. Done: fix stale paths in all Markdown files.
2. Mark target-state content separately from implemented content.
3. Done: fix `c4_container_v3.puml` undeclared aliases.
4. Done: fix `c4_component_v3.puml` undeclared aliases.
5. Done: standardize diagram filenames in Markdown and PUML.
6. Done: vendor C4 PlantUML includes.
7. Add a `docs/adr` or `x_bank-core/adr` location for ADRs referenced by the strategy docs.
8. Add a script or Maven profile to render all PUML diagrams.

Acceptance criteria:

- Every `.puml` source renders from a clean checkout.
- Every Markdown link to a local source file resolves.
- Generated `.png`/`.svg` files are regenerated from current `.puml` sources.

### Phase 2: Consolidate the Runtime Architecture

Goal: eliminate competing orchestration models.

Tasks:

1. Decide that `AgentHarness` is the v3 runtime model.
2. Done: register `OpenFinanceWorkflowImpl` with Temporal as the intended managed-harness workflow.
3. Register `RequirementOrchestratorActivitiesImpl` and `AgentHarnessActivitiesImpl` in the Temporal worker.
4. Update `IntentListener` to start the selected workflow and payload contract.
5. Done: quarantine legacy `services` and `agents` classes that throw `UnsupportedOperationException`.
6. Replace string result conventions with typed results and enums.
7. Move hardcoded `AgentConfiguration` into configuration files or persistence.

Acceptance criteria:

- There is one documented Temporal workflow path.
- The Kafka listener starts that path.
- No active Spring bean exposes unsupported activity methods.

### Phase 3: Implement Security and Compliance Guardrails

Goal: make the claimed controls executable.

Tasks:

1. Implement `SecurityConfig` for the chosen security profile.
2. Implement `CdeVerifier` with DPoP, mTLS certificate hash, and CDE route checks.
3. Partially done: implement `PiiMaskerFilter` for email, UAE mobile, UAE IBAN, and PAN-like data. Customer IDs and card tokens remain.
4. Partially done: implement `LogSanitizer` as a reusable sanitizer wrapper. Logging appender/filter wiring remains.
5. Add deterministic compliance rules for critical hard stops.
6. Done: add write filters and initial trust scoring before memory writes.
7. Add a kill-switch abstraction for SPIFFE/workload identity revocation, even if the first adapter is a no-op local implementation.
8. Done: move database secrets out of `application.yml` and manifests.

Acceptance criteria:

- Tests prove PII and CHD are masked before logging or memory persistence.
- CDE bypass examples fail closed.
- App startup fails without required security configuration outside local profile.

### Phase 4: Build the Data and Integration Foundation

Goal: replace mock strings with governed schemas and ports.

Tasks:

1. Add Flyway migrations for regulatory rules, account schema, card schema, audit events, and TRA records.
2. Replace `ddl-auto: update` with validated migrations.
3. Implement a real pgvector adapter or explicit JDBC vector query boundary.
4. Add seed regulatory rules for local testing.
5. Define DTOs/schemas for PRD tasks, BIAN mappings, LLD schemas, compliance decisions, TRA reports, and RTM entries.
6. Create outbound ports for Jira, Confluence, Jama, Alfabet/CMDB, ArgoCD, and notification providers.
7. Keep mock adapters but label them as local/dev only.

Acceptance criteria:

- Domain services consume and produce typed objects.
- Local database setup is reproducible from migrations.
- Mock adapters cannot be accidentally used under production profile.

### Phase 5: Implement Quality, Governance, and Observability

Goal: turn governance and quality claims into measurable behavior.

Tasks:

1. Implement `QualityGates` as blocking checks.
2. Expand `TriangleValidator` to compare PRD, Jama, code endpoints, and deployment metadata.
3. Implement `DebtCalculator`.
4. Replace stdout logging with structured logging and trace IDs.
5. Emit metrics for tokens, tool calls, workflow duration, compliance outcomes, CAB wait time, and DORA aggregates.
6. Implement TRA report generation as a deterministic artifact.
7. Implement CAB approval state with auditable identity metadata.

Acceptance criteria:

- A failed compliance rule produces a traceable hard stop and TRA artifact.
- DORA and workload metrics are team-level and anonymized.
- Governance events are auditable end to end.

### Phase 6: Make the Platform Deployable

Goal: make Kubernetes/OpenShift manifests match the architecture.

Tasks:

1. Add Dockerfile and local compose profile or remove those instructions from README.
2. Add missing headless services for Redis and PostgreSQL.
3. Pin all container images.
4. Add readiness/liveness probes.
5. Add Secrets/ConfigMaps and remove hardcoded passwords.
6. Add NetworkPolicies for harness, Redis, PostgreSQL, Kafka, Temporal, and LLM endpoints.
7. Document external dependencies: Temporal, MSK/Kafka, Kong, vLLM, ArgoCD, IdP, Jama, Jira, Confluence, and Alfabet.
8. Add profile-specific config for local, test, and OpenShift.

Acceptance criteria:

- A local developer can run the app with documented dependencies.
- OpenShift manifests do not contain plaintext secrets.
- Manifest validation passes in CI.

### Phase 7: Raise Test Maturity

Goal: make the architecture safe to change.

Tasks:

1. Add real workflow tests with Temporal test environment.
2. Add Spring slice tests for security filters and controllers.
3. Add integration tests for pgvector queries.
4. Add contract tests for tool schemas.
5. Add PlantUML render tests.
6. Add docs link validation.
7. Add Kubernetes manifest validation.
8. Add an architecture test to prevent reintroducing legacy unsupported agent beans.

Acceptance criteria:

- Critical claims have tests: security, compliance hard-stop, memory filtering, workflow pause/resume, and RTM traceability.
- CI runs unit tests, integration tests, diagram checks, and manifest validation.

## 6. Recommended First Five Pull Requests

1. Build baseline PR:
   - Done: align Java/Spring Boot/Mockito/Byte Buddy on the Java 21 baseline.
   - Done: make compile, tests, and package pass.
   - Done: move harness memory tests to temp directories.

2. Diagram and docs truth PR:
   - Done: fix broken PlantUML aliases.
   - Done: correct stale file paths.
   - Mark target-state vs implemented capabilities.

3. Runtime consolidation PR:
   - Make managed `AgentHarness` and `OpenFinanceWorkflowImpl` the selected v3 runtime.
   - Done: register required managed-harness Temporal activities.
   - Remove or disable unsupported legacy agent beans.

4. Security skeleton-to-MVP PR:
   - Implement PII masking, log sanitization, CDE verification, and secret externalization.
   - Add tests for each.

5. Data foundation PR:
   - Add Flyway migrations and seed rules.
   - Replace mock pgvector embedding behavior with a defined adapter boundary.
   - Remove `ddl-auto: update` outside local profile.

## 7. Refactor Backlog

Priority 0:

- Done: fix Java/toolchain mismatch.
- Done: fix package failure.
- Done: fix Mockito/Byte Buddy test failure.
- Done: remove hardcoded database secrets.
- Done: fix broken PUML aliases.
- Done: prevent raw memory writes of unfiltered context.
- Done: enforce required runtime configuration outside local/test profiles.
- Done: add initial trust scoring before long-term memory writes.

Priority 1:

- Done: consolidate Temporal workflow path.
- Done: quarantine unsupported legacy agent methods from active Spring registration.
- Implement security classes.
- Add Flyway migrations.
- Done: fix README instructions for missing Docker Compose and scripts.
- Done: register managed harness activities in Temporal.

Priority 2:

- Add REST controllers and API DTOs for the documented account/card endpoints.
- Implement typed compliance decisions.
- Add real Confluence/Jira/Jama/Alfabet adapter ports.
- Add structured logging and metrics.
- Add Kubernetes headless services and probes.

Priority 3:

- Generate TRA PDFs.
- Implement DORA aggregation.
- Implement Tech Radar/debt backlog generation.
- Add CAB identity audit trail.
- Add full diagram render automation.

## 8. Final Readiness View

Current maturity:

- Documentation maturity: high target-state coverage, medium implementation accuracy.
- Diagram maturity: good coverage, needs source repair.
- Code maturity: scaffold/prototype.
- Security maturity: low implementation completeness.
- Data maturity: low to medium.
- Platform maturity: early manifest scaffold.
- Test maturity: low to medium, currently blocked by toolchain.

Recommended next state:

Treat the current repository as a strong architectural prototype. The next milestone should not be more scope. It should be a disciplined hardening pass that makes the build reliable, diagrams reproducible, runtime path singular, and security controls real.

---

## 9. 2026-11-18 TOGAF 10 ADM Cycle Review & Remediation Update

- **Toolchain Aligned:** Maven build (`pom.xml`) runs on **Java 26 JVM** (Java 21 LTS bytecode target under Spring Boot 3.2.3) with ByteBuddy `1.17.5` and JaCoCo `0.8.15`; Spring Boot `4.1.x` migration tracked in `EAF-US-025`.
- **Root Documentation & Path Reconciliation:** Stale `app/...`, `docker-compose.yml`, and nonexistent `ConfluenceAdapter`/`JiraWebhookAdapter`/`JiraAdapter`/`SeedPgvector`/`CmdbCdcListener` references in `README.md` and `*_v3.md` were aligned to actual `src/main/java/com/xbank/harness/...` classes, `compose.yaml`, and `infrastructure/k8s/`, with explicit Implemented / Planned / Target-State status tags.
- **ADR & Governance Fixes:** Completed `ADR-004`, added `ADR-005` & `ADR-006` in [`x_bank-core/2_strategic_decisions_v3.md`](x_bank-core/2_strategic_decisions_v3.md), and fixed Markdown table formatting in [`x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md).
- **TOGAF ADM Artifacts Created:** Added [`docs/togaf_adm_cycle_review_v3.md`](docs/togaf_adm_cycle_review_v3.md), [`BACKLOG.md`](BACKLOG.md), [`TODO.md`](TODO.md), and [`x_bank-core/togaf_adm_cycle_v3.puml`](x_bank-core/togaf_adm_cycle_v3.puml) (`.svg`/`.png`), plus synchronized C4 Container, Component, and Kubernetes Deployment diagrams.

![TOGAF ADM Cycle](x_bank-core/togaf_adm_cycle_v3.svg)
