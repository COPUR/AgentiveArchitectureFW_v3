# Application Architecture - EA-Agentive-Platform v3

The application architecture defines how approved enterprise context becomes governed Agent-FTE execution. It maps API boundaries, dynamic tool domains, model-agnostic routing, Jira collaboration, Semantic Triangle checks, and evidence generation to the current repository structure.

Core principle: **Agent = Model Profile + Managed Harness + Bounded Skill + Governed Context**.

## 1. Low-Level API Specifications
*   **Implementation Code**: `src/main/java/com/xbank/harness/Application.java` & `src/main/java/com/xbank/harness/Entities.java`
*   **Implementation Status**: Spring Boot entry point exists; endpoint DTOs and REST controllers for account/card flows remain planned.
*   **Mechanism**:
    *   The target API layer defines FAPI2-compliant API routes:
        *   `GET /api/v1/accounts/{accountId}/balance` (for account balance queries over mTLS).
        *   `POST /api/v1/cards/authorize` (for secure, token-based card authorizations inside the isolated CDE).
    *   `Entities.java` is currently a placeholder for Jackson JSON schemas representing input and output payloads (e.g., DPoP signature models, cert-hash validations, and JSON schemas).

## 2. Gateway and Security Boundary (State 0)

*   **Mechanism**: The gateway is the controlled ingress boundary. Webhooks are checked for identity, prompt injection, DLP, quota, and policy posture before the managed harness receives a task. The semantic cache can bypass full model execution when a previously approved equivalent intent exists.

## 3. The Dynamic Tool Domains (Managed Harness Architecture)
Specialized Agent-FTE roles are mapped to bank architecture responsibilities and exposed as toolsets for the dynamic `AgentHarness`:

*   **Agent 1 (Ingestion & Context Collector - Squad Tier)**: Implemented in `src/main/java/com/xbank/harness/ingestion/`. Tools to poll Jira backlog streams and extract HLD/LLD specs from Confluence XHTML.
*   **Agent 2 (Infrastructure & Topology - Squad Tier)**: Implemented in `src/main/java/com/xbank/harness/topology/`. Translates logical contexts into LLD schema definitions, mapping active database topologies using `VectorSearchService` and CMDB GraphQL APIs.
*   **Agent 3 (Regulatory Compliance Gate - Guild Tier)**: Implemented in `src/main/java/com/xbank/harness/compliance/`. Intercepts schemas, executes graceful degradation over vector embeddings (pgvector/Qdrant) for CBUAE/PCI-DSS v4 rules, and employs memory write-filters.
*   **Agent 4 (HITL Governance Facilitator - Tribe Tier)**: Implemented in `src/main/java/com/xbank/harness/governance/`. Coordinates stakeholders via Enterprise IdP (RBAC) and compiles CAB/ARB board slides (`JiraConnector`).
*   **Agent 5 (Architecture Quality Auditor - Chapter Tier)**: Implemented in `src/main/java/com/xbank/harness/quality/`. Performs Semantic Triangle checks on running code and computes anonymized DORA telemetry.
*   **Agent 10 (Business Architect - Business Architecture Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent10BusinessArchitect.java`. Establishes Open Finance business capability, value stream, Nebras Standards/Ozone Connect/API Hub alignment, Envoy-style gateway policy posture, and FINOS-aligned architecture inputs before technical decomposition.
*   **Agent 6 (Open Finance Microservices Layer HLD/LLD Software Architect - Center of Excellence Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent6OpfMicroservicesArchitect.java`. Closes the Agent-FTE to ACL/Mediator gap by generating OPF domain HLD/LLD boilerplate, hexagonal package boundaries, ACL mappings, mediator commands, transactional outbox flows, Silver Copies, load estimates, and JVM/resilience guidance.
*   **Agent 7 (FullStack Brand-Agnostic DevSecOps Engineer - Platform Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent7DevSecOpsEngineer.java`. Builds technology-stack-aware DevSecOps evidence gates from CMDB deployment destinations without locking the architecture to one tool vendor.
*   **Agent 8 (DATA Architect - Data Governance Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent8DataArchitect.java`. Analyzes Agent6 LLD output and Agent10 capability context against Jira/Confluence data bibles, then produces regulated LFI data requirements, contracts, retention, lineage, lifecycle, Silver Copy, ABAC/provenance, and projection/indexing controls.
*   **Agent 9 (SRE Reviewer - Reliability Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent9SreReviewer.java`. Reviews Agent6 LLDs and Agent7 evidence with Nebras operational data and DORA metrics, then emits SLOs, JVM tuning, SRE-agent workflows, HLD T-shirt sizing, error budget checks, runbooks, and Jira add-ons for the next SDLC release.

The reusable design pattern skillset for these tools is implemented in `src/main/java/com/xbank/harness/architecture/skillset/OpfArchitectureSkillset.java` and documented in `x_bank-core/9_opf_microservices_automation_line_v3.md`.

## 4. Jira Work Ledger and Agent Collaboration
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/JiraWorkItemClassifier.java`, `src/main/java/com/xbank/harness/agents/tools/JiraAgentUpdateTool.java`, and `src/main/java/com/xbank/harness/agents/tools/JiraConnector.java`
*   **Implementation Status**: Jira classification and update-preparation tools are executable. A real outbound Jira adapter remains planned; current update tools produce side-effect-safe mutation payloads for audit, testing, and future connector submission.
*   **Mechanism**:
    *   `JiraWorkItemClassifier` determines whether incoming work is a Jira project/container, initiative, epic, story, task, sub-task, bug, spike, risk, tech debt, change, or incident.
    *   `JiraAgentUpdateTool` lets all configured agents record discussion notes, follow-ups, assignments, commitments, status updates, blockers, and links against opened Jira issues.
    *   Jira update text is sanitized before persistence or outbound submission so PII and card-like data do not leak into Jira comments.
    *   Agent tool permissions distinguish `READ_JIRA`, `COMMENT_JIRA`, `ASSIGN_JIRA`, `RECORD_COMMITMENT`, and `WRITE_JIRA`.
    *   `TaskDTO` carries `jiraKey`, `workItemType`, `parentKey`, `assignee`, and `commitments` so Temporal workflows preserve Jira context across agent execution.

## 5. Model-Agnostic LLM Routing
*   **Implementation Code**: `src/main/java/com/xbank/harness/core/harness/LlmProvider.java`, `src/main/java/com/xbank/harness/core/harness/ModelCatalog.java`, `src/main/java/com/xbank/harness/core/harness/ModelSelector.java`, and `src/main/java/com/xbank/harness/core/harness/RestLlmProvider.java`
*   **Implementation Status**: The harness now selects a `LlmModelProfile` per task. `application.yml` declares GPT, Claude, Gemini, and local vLLM-style candidate profiles. `RestLlmProvider` currently expects OpenAI-compatible gateway payloads; native provider adapters remain planned.
*   **Mechanism**:
    *   Agent configuration declares required model capabilities and scoring weights, not only a static model name.
    *   `ModelSelector` filters profiles by capability and allowed profile constraints, then scores eligible profiles by quality, benchmark, economy, latency, and context-window fit. The selector now also receives estimated token demand so the selected route can publish projected cost in the decision reason.
    *   `AgentHarness` stores the selected profile id and routing reason on `AgentConfiguration` for audit and evidence.
    *   Memory remains model neutral: `PersistentMemoryManager` stores sanitized task context, not provider-specific state or tokenizer-specific artifacts.

## 6. AI Economy and Budget Governance
*   **Implementation Code**: `src/main/java/com/xbank/harness/core/economy/TokenEstimator.java`, `src/main/java/com/xbank/harness/core/economy/PromptContextCompiler.java`, `src/main/java/com/xbank/harness/core/economy/AiEconomyLedger.java`, and `src/main/java/com/xbank/harness/core/harness/AgentHarness.java`
*   **Implementation Status**: Deterministic token/cost estimation, context compaction, per-call budget gates, and in-memory economy journaling are implemented. Provider-native usage reconciliation, persistent ledger storage, dashboards, and semantic cache savings attribution remain planned.
*   **Mechanism**:
    *   `PromptContextCompiler` compacts prior memory deterministically before each task so historical context does not expand without control.
    *   `TokenEstimator` estimates system prompt, task prompt, tool schema, tool-call, and text output token demand without binding the harness to a vendor tokenizer.
    *   `AgentConfiguration` carries `maxInputTokens`, `maxOutputTokens`, `maxTotalTokens`, `maxEstimatedCostUsd`, and `workItemReference`.
    *   `AgentHarness` enforces budget gates before every model invocation, including later loop iterations after tool results inflate context.
    *   `AiEconomyLedger` records `MODEL_CALL` and `MODEL_BUDGET_BLOCK` events by session, agent, work item, model profile, token volume, and estimated cost.
    *   Prompt optimization is not a mandatory runtime agent. The synchronous path uses deterministic compilation and budget enforcement; future optimizer agents should operate as advisory/offline improvement loops with bypass and circuit-breaker behavior.

## 7. The Semantic Triangle Code Reconciliation Check
*   **Implementation Code**: `src/main/java/com/xbank/harness/evaluation/TriangleValidator.java` & `src/main/java/com/xbank/harness/evaluation/QualityGates.java`
*   **Implementation Status**: `TriangleValidator` provides a deterministic RTM completeness check. `QualityGates` now exposes executable pass/fail gates for RTM, tests, security evidence, and Context Evidence Pack attachment; repository and deployment metadata reconciliation remains planned.
*   **Mechanism**:
    *   The `TriangleValidator.java` programmatically compares the running source code (GitHub) with the approved logical architecture models (HLD/LLD) and Confluence requirements (PRD).
    *   The `QualityGates.java` component acts as a blocking check contract inside CI/CD. A future pipeline integration should prevent ArgoCD from sync-deploying code to Kubernetes/OpenShift if specification drift is detected.
