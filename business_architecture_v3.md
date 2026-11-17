# Business Architecture & Scrum Execution — AgentiveArchitectureFW_v3

Within the decoupled Business Architecture of X_Bank, the agile planning lifecycle, BIAN domain alignments, and Scrum ceremonies map to the components under `src/main/java/com/xbank/harness/`. Items are marked explicitly as **Implemented** or **Planned / Target-State** per the [TOGAF 10 ADM Cycle Review](docs/togaf_adm_cycle_review_v3.md).

## 1. Requirements Ingestion & Mapping (The Scrum Backlog)
*   **Confluence Space Templates & PRDs** *(Implemented Connector)*: Extracted via [`src/main/java/com/xbank/harness/agents/tools/ConfluenceConnector.java`](src/main/java/com/xbank/harness/agents/tools/ConfluenceConnector.java) (`ToolDefinition`). Production Confluence REST adapter port is planned (`EAF-US-008`).
*   **Blueprint & Requirement Domain Service** *(Implemented Baseline)*: Processed by [`src/main/java/com/xbank/harness/ingestion/application/service/IngestionService.java`](src/main/java/com/xbank/harness/ingestion/application/service/IngestionService.java) implementing `IngestionUseCase` (`src/main/java/com/xbank/harness/ingestion/application/port/in/IngestionUseCase.java`) over `Requirement` domain records.
*   **Intent & Approval Triggers** *(Implemented Kafka + Temporal Signal)*: Inbound orchestration intents arrive via [`src/main/java/com/xbank/harness/orchestration/adapter/in/kafka/IntentListener.java`](src/main/java/com/xbank/harness/orchestration/adapter/in/kafka/IntentListener.java) and trigger `OpenFinanceWorkflowImpl` (`approveCab(boolean)` Temporal signal for HITL approvals; dedicated Jira webhook adapter is planned under `EAF-US-008`).
*   **Jira Backlog Generation** *(Implemented Connector)*: Executed via [`src/main/java/com/xbank/harness/agents/tools/JiraConnector.java`](src/main/java/com/xbank/harness/agents/tools/JiraConnector.java) (`create_jira_ticket` `ToolDefinition`).
*   **BIAN Domain Alignment** *(Implemented Keyword Prototype / Typed Enum Planned)*: `IngestionService` maps requirement text to BIAN domains; upgrading from keyword checks to typed BIAN service-domain enums is tracked in `EAF-US-007`.

## 2. Scrum Ceremonies in the SDLC & TOGAF ADM Cycle
*   **Sprint Planning (ADM Phases A, B, C, D)**:
    *   *Mechanism:* `RequirementOrchestratorActivitiesImpl` and `IngestionService` decompose approved PRDs into structured `TaskDTO` items before sprint commitment (`OpenFinanceWorkflowImpl`), checking capability reuse across [`BACKLOG.md`](BACKLOG.md).
*   **Daily Standup (ADM Phase G — Implementation Governance)**:
    *   *Mechanism:* `ComplianceUseCase` / `ComplianceService` (target integration with `CdeVerifier` and CI/CD gates in `EAF-US-018`) detects CDE and PII boundary violations and surfaces hard-stops during standup.
*   **Sprint Review & Demo (ADM Phases E & F — Opportunities, Solutions & Migration)**:
    *   *Mechanism:* `QualityUseCase` / `QualityService` and `TriangleValidator` *(scaffold — `EAF-US-023`)* validate running code against Confluence/PRD baselines and [`x_bank-core/`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md) ADRs.
*   **Stakeholder Sign-Off Facilitation (Agent 4 — Governance)**:
    *   *Mechanism:* [`src/main/java/com/xbank/harness/governance/application/service/GovernanceService.java`](src/main/java/com/xbank/harness/governance/application/service/GovernanceService.java) (`GovernanceUseCase`) coordinates HITL CAB/CISO approvals paused cleanly on `OpenFinanceWorkflowImpl`'s `Workflow.await(() -> cabVoteReceived)`.
*   **Sprint Retrospective (ADM Phase H — Architecture Change Management)**:
    *   *Mechanism:* `TokenTracker`, `DebtCalculator` *(scaffold)*, and [`x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md) drive Tech Radar assessments and refactoring cards in [`BACKLOG.md`](BACKLOG.md).
