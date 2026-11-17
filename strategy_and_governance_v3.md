# Strategy, Governance & Roadmaps — AgentiveArchitectureFW_v3

The Strategy & Governance domain aligns the Architecture Development Method (ADM) cycle, Architectural Decision Records (ADRs), Tech Radar, Technical Debt Index (TDI), and enterprise integration boundaries with [`BACKLOG.md`](BACKLOG.md) and [`TODO.md`](TODO.md).

## 1. Strategic Architectural Decision Records (ADRs)
*   **Canonical Sources** *(Implemented Documentation)*: [`x_bank-core/1_system_codex_v3.md`](x_bank-core/1_system_codex_v3.md) and [`x_bank-core/2_strategic_decisions_v3.md`](x_bank-core/2_strategic_decisions_v3.md), paired with system prompt templates in [`src/main/java/com/xbank/harness/prompts/Templates.java`](src/main/java/com/xbank/harness/prompts/Templates.java).
*   **Active ADRs**:
    *   **ADR-001**: Localized AI Orchestration for Data Sovereignty.
    *   **ADR-002**: Event-Driven Transaction Temporal Pattern.
    *   **ADR-003**: OAuth 2.1 & FAPI2 Compliance.
    *   **ADR-004**: Zero-Trust Log Sanitization (`PiiMaskerFilter`, `LogSanitizer`, `PersistentMemoryManager`).
    *   **ADR-005**: Managed Harness Runtime & Legacy Agent Quarantine (`AgentHarness`, `LegacyAgentQuarantineTest`).
    *   **ADR-006**: Memory Trust Scoring & Fail-Closed Runtime Config Validation (`MemoryTrustScorer`, `RequiredRuntimeConfigValidator`).

## 2. Zero Trust Incident Response (Kill Switch)
*   **Target-State Mechanism**: Anomalous agent behavior or unauthorized memory/CDE access triggers SPIFFE workload identity revocation and freezes persistent memory writes (`MemoryTrustScorer` provides the in-process low-trust write-block baseline today).

## 3. X_Bank Enterprise Tech Radar
*   **Governance Specification** *(Implemented Spec)*: Defined in [`x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md) (`Adopt`, `Trial`, `Assess`, `Hold`). Automated repository drift ingestion via `Agent5Dora` (currently quarantined/reference) and `QualityService` is tracked in `EAF-US-024`.

## 4. Technical Debt Index & Strategic Decision Helper
*   **Specification & Scaffold**: Build-vs-Buy weighted scoring matrix (`8.4.3`) and TDI formula live in [`x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md); [`src/main/java/com/xbank/harness/observability/DebtCalculator.java`](src/main/java/com/xbank/harness/observability/DebtCalculator.java) is an early scaffold tracked under `EAF-US-023`.

## 5. Software AG Alfabet & CMDB Integration
*   **Tool Baseline**: [`src/main/java/com/xbank/harness/agents/tools/AlfabetClient.java`](src/main/java/com/xbank/harness/agents/tools/AlfabetClient.java) provides a stub `ToolDefinition` (`query_alfabet_cmdb`) invoked by `AgentHarness`; production Alfabet REST sync and ServiceNow CMDB CDC Kafka consumption are target-state capabilities (`EAF-US-008`).

## 6. Chapter Developer Performance & Psychological Safety
*   **Telemetry Boundary**: [`src/main/java/com/xbank/harness/observability/TokenTracker.java`](src/main/java/com/xbank/harness/observability/TokenTracker.java) and [`ObservabilityLifecycleHooks.java`](src/main/java/com/xbank/harness/core/harness/ObservabilityLifecycleHooks.java) instrument tool invocations; anonymized team-level DORA rollup without individual surveillance is tracked under `EAF-US-023` / `EAF-US-024`.
