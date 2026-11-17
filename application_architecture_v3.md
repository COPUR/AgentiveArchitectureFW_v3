# Application Architecture — AgentiveArchitectureFW_v3

The BDAT Application Architecture governs the Spring Boot runtime (`Java 26`), the Managed Harness loop (`Agent = Model + Managed Harness + Dynamic Tools`), hexagonal domain packages, and evaluation gates under `src/main/java/com/xbank/harness/`.

## 1. Entry Point & Planned Open Finance API Specifications
*   **Implemented Entry Point**: [`src/main/java/com/xbank/harness/Application.java`](src/main/java/com/xbank/harness/Application.java) boots the Spring Boot 3.2.3 Managed Harness and validates runtime config outside `local`/`test` via [`RequiredRuntimeConfigValidator.java`](src/main/java/com/xbank/harness/config/RequiredRuntimeConfigValidator.java). (`Entities.java` and `Demo.java` are lightweight baseline placeholders.)
*   **Planned FAPI2 REST Controllers (`EAF-US-016`)**:
    *   `GET /api/v1/accounts/{accountId}/balance` (account balance queries over mTLS + DPoP).
    *   `POST /api/v1/cards/authorize` (tokenized card authorizations inside the isolated CDE).
    *   Controller/DTO implementation is tracked in [`BACKLOG.md`](BACKLOG.md) under `EAF-US-016` and [`TODO.md`](TODO.md).

## 2. Core Managed Harness & Dynamic Tool Domains
The active runtime consolidates execution into [`AgentHarness`](src/main/java/com/xbank/harness/core/harness/AgentHarness.java) and [`OpenFinanceWorkflowImpl`](src/main/java/com/xbank/harness/orchestration/adapter/in/temporal/OpenFinanceWorkflowImpl.java) (legacy `agents/*` and `services/*` classes are deprecated and quarantined from Spring registration per `LegacyAgentQuarantineTest`):

*   **Managed Harness Core** (`src/main/java/com/xbank/harness/core/harness/`):
    *   `AgentHarness`: Iterative dynamic tool-calling loop (`maxIterations = 10`) scoped by `AgentConfiguration`, loading/saving memory through `MemoryManager` (`PersistentMemoryManager` + `MemoryTrustScorer`).
    *   `RestLlmProvider` (`LlmProvider`): Fail-closed OpenAI-compatible HTTP client requiring explicit endpoint/API-key config.
    *   `ObservabilityLifecycleHooks` (`HarnessLifecycleHooks`): Invokes `TraceLogger` and `TokenTracker` before/after each `ToolDefinition` execution.
*   **Five Bounded Domain Packages** (each with `application/port/in/` + `application/service/`):
    1.  **Ingestion (`ingestion/`)**: `IngestionUseCase` / `IngestionService`, `Requirement`, plus `ConfluenceConnector` and `JiraConnector` tools under `agents/tools/`.
    2.  **Topology (`topology/`)**: `TopologyUseCase` / `TopologyService`, paired with `AlfabetClient` and `VectorSearchService`.
    3.  **Compliance (`compliance/`)**: `ComplianceUseCase` / `ComplianceService`, `RegulatoryRuleEntity`, `RegulatoryRuleRepository`, `VectorRuleAdapter`.
    4.  **Governance (`governance/`)**: `GovernanceUseCase` / `GovernanceService` & Temporal HITL CAB signal `approveCab(boolean)`.
    5.  **Quality (`quality/`, `evaluation/`, `observability/`)**: `QualityUseCase` / `QualityService`, `TokenTracker`, `TraceLogger`, plus evaluation scaffolds `TriangleValidator` and `QualityGates`.

## 3. Component Maturity Matrix (Implemented vs Planned vs Target-State)

| Component / Package | Actual Location (`src/main/java/com/xbank/harness/`) | Status | Next Backlog Item |
| :--- | :--- | :--- | :--- |
| `AgentHarness`, `RestLlmProvider`, `ObservabilityLifecycleHooks` | `core/harness/` | **Implemented** | `EAF-US-014` |
| `OpenFinanceWorkflowImpl`, `IntentListener`, `TemporalConfig` | `orchestration/` | **Implemented** | `EAF-US-014`, `EAF-US-017` |
| `PersistentMemoryManager`, `MemoryTrustScorer`, `PiiMaskerFilter`, `LogSanitizer` | `core/memory/`, `security/` | **Implemented** | `EAF-US-010`, `EAF-US-011` |
| `RequiredRuntimeConfigValidator` | `config/` | **Implemented** | — |
| `IngestionService`, `TopologyService`, `ComplianceService`, `GovernanceService`, `QualityService` | `*/application/service/` | **Prototype / Mock** | `EAF-US-007`, `EAF-US-008`, `EAF-US-015` |
| `CdeVerifier`, `SecurityConfig`, `QualityGates`, `TriangleValidator`, `DebtCalculator` | `security/`, `config/`, `evaluation/`, `observability/` | **Shell / Planned** | `EAF-US-018`, `EAF-US-023` |
| Account Balance & Card Auth REST Controllers | *(not yet created)* | **Planned** | `EAF-US-016` |
| Kong AI Gateway Security LLM & gVisor/WasmEdge Sandbox | *External / Infra Target* | **Target-State** | [`docs/togaf_adm_cycle_review_v3.md`](docs/togaf_adm_cycle_review_v3.md) |
