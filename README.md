# EA-Agentive-Platform v3

<p align="center">
  <img src="https://img.shields.io/badge/Architecture-TOGAF_ADM-blue" />
  <img src="https://img.shields.io/badge/Engine-Java%20%7C%20Spring_Boot-green" />
  <img src="https://img.shields.io/badge/Compliance-CBUAE_3%2F2025%20%7C%20PCI__DSS_v4-red" />
  <img src="https://img.shields.io/badge/AI-Agentive%20Multi--Agent-purple" />
</p>

**EA-Agentive-Platform v3** is an enterprise architecture platform for governed Agent-FTE delivery. It turns approved enterprise context into accountable architecture work, executes that work through a managed harness, and returns evidence, cost, risk, and decisions traceable by work item.

The investment thesis is simple: do not fund AI as a loose tool. Fund governed architecture capacity as a reusable platform.

## Implementation Baseline

- Runtime code baseline: Java 26 and Maven.
- Traceability baseline: W3C Trace Context with `traceparent` and `tracestate`.
- Audit-time baseline: epoch milliseconds/seconds for machine correlation, with ISO UTC where human readability helps.
- Context baseline: Enterprise Context Architecture (ECA) prepares governed `ContextProfile` and `ContextEvidencePack` artifacts before `AgentHarness` execution.

## Project Identity and Domain Scope

**EA-Agentive-Platform v3** is the platform and repository identity. **Open Finance / OPF** is a regulated domain specialization served by the same EA harness, especially through Agent6-Agent10. OPF naming must be used only for domain workstreams, skillsets, bounded contexts, APIs, and regulatory evidence; it must not be used as the platform or repository name.

The checked-in package namespace `com.xbank` and folder `x_bank-core/` are retained as legacy internal scaffolding names for this v3 refactor. They do not define the product name. A package/folder migration can be planned separately because it would touch Java imports, Maven coordinates, diagrams, and documentation links together.

---

## Architecture Equation

EA-Agentive-Platform does not expose uncontrolled LLM access to production workflows. Stateless model compute is wrapped by a managed execution model with context, tool, economy, evidence, and human-approval gates.

`Agent = Model Profile + Managed Harness + Bounded Skill + Governed Context`

### The Three Layers of Agent Engineering
*   **Prompt Engineering**: This layer establishes the agent's identity and persona. It functions as the foundational instruction set that tells the agent who they are and how they should behave. 
*   **Context Engineering**: This layer manages memory and information efficiency. It utilizes techniques such as RAG (Retrieval-Augmented Generation), tool calling, and MCP to load relevant data and manage the context window effectively. 
*   **Harness Engineering**: This is an orchestration layer that moves beyond simple input/output. It creates a controlled environment for the agent, implementing strict rules, iterative loops, and step-by-step task management to ensure complex, long-duration projects are completed accurately. 

### Managed Harness Execution

The managed harness applies a controlled, iterative execution pattern:
*   **Structured Requirements**: The process begins by generating a comprehensive product requirement document, which the `RequirementOrchestratorActivities` converts into structured JSON tasks.
*   **Iterative Looping**: Instead of a single-shot approach, the system enters a loop where it selects, executes, tests, and documents only one specific task at a time.
*   **Isolated State Management**: Each iteration provides the agent with a fresh, clean set of both prompts and context, preventing memory degradation.
*   **Managed Harness (Configuration-Driven)**: Instead of rigid logic, agents are dynamically configured via API payloads (`AgentConfiguration`). The Harness handles generic tool execution, cross-session memory (`PersistentMemoryManager`), automated model routing (`ModelSelector`), model catalog metadata (`ModelCatalog`), and provider abstraction (`LlmProvider` / `RestLlmProvider`).

The model is a replaceable compute choice. The durable asset is the harness, context, skills, controls, and evidence around it.

### Model-Agnostic Routing

The platform is model agnostic at the harness boundary. Agents do not call GPT, Claude, Gemini, local vLLM, or any other model directly. They call the `LlmProvider` contract through `AgentHarness`, and the harness selects a `LlmModelProfile` from the configured catalog before each task.

Configuration does not replace automation. It defines candidate model profiles, required capabilities, allowed profiles, and scoring weights. `ModelSelector` then chooses the best eligible profile using quality, benchmark, economy, latency, and context-window signals. Explicit `pinnedModelProfileId` is reserved for deterministic override or break-glass operations.

The current `RestLlmProvider` speaks an OpenAI-compatible REST payload, so GPT, Claude, Gemini, and local models can be routed through compatible gateways such as Kong, LiteLLM, Bedrock-compatible adapters, or vLLM endpoints. Native provider adapters can be added behind the same `LlmProvider` contract without changing agent tools, memory, or workflow logic.

### AI Economy Control Plane

The v3 harness now treats AI cost as a governed runtime signal, not an after-the-fact spreadsheet. `PromptContextCompiler` deterministically compacts prior context before execution, `TokenEstimator` estimates input/tool/output demand, `ModelSelector` includes projected token cost in its routing reason, and `AiEconomyLedger` records model-call and budget-block events by agent, session, model profile, and Jira/work-item reference.

This is intentionally not implemented as a mandatory central prompt optimizer agent. The deterministic compiler and budget gate are in the harness path; an optimizer agent can be added later as an advisory/offline improvement loop, but it should not become a single point of failure for model invocation.

![Agent Economy and ROI Diagram](x_bank-core/agent_economics_roi_v3.png)

### Agent-FTE Employment Model

Agent-FTEs are governed digital workers, not actors without accountability. Each agent has a bounded role, allowed tools, memory scope, stop condition, RACI owner, approved skill pack, budget policy, and evidence duty. Digital labor is fundable because it is accountable, metered, reversible, and auditable.

![Agent-FTE Operating Model](x_bank-core/agent_fte_operating_model_v3.png)

![C4 Context Diagram](x_bank-core/c4_context_v3.png)

### Enterprise Context Architecture Pre-flight
ECA is a context plane, not an eleventh agent and not embedded inside `AgentHarness`. It normalizes enterprise sources such as Jira, Confluence, CMDB, Nebras, FINOS, policy stores, and runtime telemetry into a governed context chain:

`Enterprise Sources -> Context Requirements Registry -> Context Profile -> Policy/Provenance Gate -> AgentHarness -> Context Evidence Pack`

![Enterprise Context Architecture Diagram](x_bank-core/enterprise_context_architecture_v3.png)

The Context Profile bounds each task by business intent, source authority, classifications, allowed tools, memory scope, freshness, trust score, and HITL rules. The Context Evidence Pack records provenance, policy decisions, approvals, model/tool use, and quality metrics for every generated HLD, LLD, DevSecOps, data, and SRE artifact.

This ensures that the AI cannot hallucinate outside of strict regulatory boundaries, specifically conforming to:
- **CBUAE Circular 3/2025 (Open Finance)**
- **PCI-DSS v4 (Cardholder Data Environments)**
- **GDPR (Data Privacy & PII)**
- **FAPI2 (Financial-grade API Security)**

---

## Dynamic Tool Domains

The former rigid agent sequence is now expressed as **Dynamic Tool Domains**. The central `AgentHarness` selects tools from approved domains based on the current isolated task, policy, model route, and evidence requirements:

![C4 Harness Manager Diagram](x_bank-core/c4_harness_manager_v3.png)

1. **Ingestion Tools**: Parses Jira/Confluence webhooks to extract structured BIAN boundaries.
2. **Topology Tools (`VectorSearchService`, `AlfabetClient`)**: Queries live CMDB APIs and vector databases to synthesize low-level designs.
3. **Compliance Tools**: Intercepts designs, auditing against `pgvector` rules. Acts as a deterministic compliance breaker.
4. **Governance and Jira Collaboration Tools (`JiraConnector`, `JiraWorkItemClassifier`, `JiraAgentUpdateTool`)**: Classifies Jira work as project, initiative, epic, story, task, sub-task, bug, spike, risk, tech debt, change, or incident; creates HITL/CAB ticket drafts; and records agent follow-ups, assignments, commitments, links, blockers, and status notes.
5. **Quality Tools**: Calculates DORA metrics and tracks Workload Amplification via Semantic Triangle checks.
6. **Agent6 Open Finance Microservice Architecture Tools**: Designs OPF domain HLD/LLD boilerplate, ACL mappings, mediator commands, Silver Copies, and JVM/resilience guidance from Nebras and HITL estimates.
7. **Agent7 DevSecOps Tools**: Produces brand-agnostic DevSecOps evidence gates from HLD/LLD, technology stack, and CMDB deployment destination.
8. **Agent8 Data Architecture Tools**: Validates microservice data requirements against Jira/Confluence bibles and regulated LFI lifecycle controls using database-per-service, saga, CQRS, field-provenance, consent, and indexing patterns.
9. **Agent9 SRE Tools**: Reviews OPF LLDs with Agent7 evidence, Nebras operational data, and DORA metrics, then creates SLO, JVM, resilience, HLD T-shirt sizing, and next-release Jira add-ons.
10. **Agent10 Business Architecture Tools**: Maps Nebras API domains, TPP/API Hub/LFI flows, Envoy-style gateway policy, and FINOS business/domain/control standards into HLD inputs for Agents 6-9.

---

## Managed Runtime Implementation

The managed harness is implemented as a Spring Boot runtime with dynamic sequencing:
- **`ManagedHarnessWorkflowImpl.java`**: Temporal event-loop driving the managed iterative task execution for EA-governed domain lines.
- **`AgentHarness.java`**: The core control layer executing dynamic tool-calling via `RestLlmProvider`.
- **`ModelSelector.java` / `ModelCatalog.java`**: Automated model routing over GPT, Claude, Gemini, local vLLM, or other configured model profiles.
- **`TokenEstimator.java` / `PromptContextCompiler.java` / `AiEconomyLedger.java`**: Deterministic AI economy controls for context compaction, token/cost estimation, budget gates, and work-item-level cost journaling.
- **`ObservabilityLifecycleHooks.java`**: Injects `TraceLogger` and `TokenTracker` around every tool execution.

## Strategic SWOT Analysis
Please refer to the `x_bank-core/8_togaf_agile_radar...` document for the **3-Year TCO CapEx/OpEx breakdown** and the strategic Agentive SWOT Analysis (mitigating GPU hardware costs and TTFT constraints).


## Enterprise Technology Stack
This repository defines the following enterprise infrastructure:
- **Java / Spring Boot**: The core runtime for the Managed Agent Harness, organized into a **Hexagonal (Ports & Adapters)** Domain-Driven Design.
- **Kong Agent Gateway**: The ingress routing layer, integrated with policy, prompt-injection, and DLP controls to block prompt injections before they reach the orchestration layer.
- **Enterprise Context Architecture (ECA)**: A decoupled context pre-flight layer that turns Jira, Confluence, CMDB, Nebras, FINOS, policy, and telemetry sources into approved Context Profiles before harness execution.
- **Temporal & Kafka (MSK)**: The stateful multi-agent workflow engine orchestrating deterministic event loops between the agents.
- **Distributed Cache & Data**: An active-active clustered `Redis` for semantic vector caching and a replicated High-Availability `pgvector` PostgreSQL instance for state retention.
- **Kubernetes & OpenShift**: Workloads are deployed with strict `podAntiAffinity` for active-active redundancy and rolling updates.
- **gVisor / WasmEdge**: The WebAssembly (WASM) execution environment providing strict memory sandboxing for the agents.

---

## Code Directory Tree

This repository models the standard Maven/Spring Boot project layout of the managed framework.

```text
ea-agentive-platform-v3/
├── src/main/java/com/xbank/harness/
│   ├── Application.java                    # Spring Boot entry point
│   ├── Entities.java                       # Placeholder schema boundary
│   ├── ingestion/                          # Ingestion Domain Context (Agent 1)
│   ├── topology/                           # Topology Domain Context (Agent 2)
│   ├── compliance/                         # Compliance Domain Context (Agent 3)
│   ├── governance/                         # Governance Domain Context (Agent 4)
│   ├── quality/                            # Quality Domain Context (Agent 5)
│   ├── architecture/skillset/              # OPF design pattern skillset for Agent6-Agent10
│   ├── agents/tools/                       # Harness ToolDefinitions including Agent6-Agent10
│   ├── core/harness/                       # Model routing, LLM provider contract, tool loop, lifecycle hooks
│   ├── core/economy/                       # Token estimation, prompt compilation, AI economy ledger
│   ├── orchestration/                      # Stateful Temporal Workflow Orchestration
│   ├── evaluation/                         # RTM and quality-gate checks
│   └── security/                           # PII masking, CDE verification, log sanitization
├── infrastructure/k8s/                     # Active-Active OpenShift manifests
│   ├── 00-namespace.yaml
│   ├── 01-deployment.yaml                  # Includes PodAntiAffinity
│   ├── 02-service.yaml
│   ├── 03-route.yaml
│   ├── 04-redis-ha.yaml                    # StatefulSet for Distributed Cache
│   └── 05-postgres-ha.yaml                 # StatefulSet for Distributed Data
├── src/main/resources/application.yml      # Runtime configuration and v3 workflow flags
├── src/test/java/com/xbank/harness/        # Unit and acceptance scaffolding
└── pom.xml                                 # Package dependencies
```

---

## Getting Started

### 1. Prerequisites
- **Java 26 / Maven**
- **Docker & Docker Compose** (For testing local Kafka and PostgreSQL pgvector)
- **Temporal Server** (Running locally or via Cloud)

### 2. Local Spin Up
You can launch the mock architectural environment locally.
```bash
# Export local database credentials used by application.yml
export XBANK_DB_USERNAME=xbank_admin
export XBANK_DB_PASSWORD=change-me-local-only

# Start the supporting infrastructure (Kafka-compatible Redpanda, Redis, PostgreSQL pgvector)
docker compose up -d

# Build the Agentive Harness
mvn clean install

# Run the Application with local-profile guardrails
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Local execution expects reachable PostgreSQL, Redis, Kafka, and Temporal dependencies. `compose.yaml` supplies PostgreSQL/pgvector, Redis, and Kafka-compatible Redpanda; Temporal remains an external local or cloud dependency. For OpenShift/Kubernetes deployments, create the `postgres-credentials` Secret outside Git and apply it before `01-deployment.yaml` and `05-postgres-ha.yaml`.

---

## Core Architecture and Governance Specifications
This repository enforces strict, single-source-of-truth documentation. All structural blueprints, C4 models, and state-machine fallbacks are maintained within the `x_bank-core/` directory and natively embed their rendered `.png` diagrams:

| Specification | Core Contents |
| :--- | :--- |
| **[System Codex](x_bank-core/1_system_codex_v3.md)** | Agent Persona matrices, AI-Native Pillars, and Deterministic Circuit Breaker boundaries. |
| **[High Level Design (HLD)](x_bank-core/hld_document_v3.md)** | C4 Context/Container models, Network Flow paths, and Deployment Tier architectures. |
| **[Low Level Design (LLD)](x_bank-core/lld_document_v3.md)** | Temporal Sequence Workflows, Component Technology matrices, and DB Data Dictionaries. |
| **[Enterprise Governance](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md)** | Human-in-the-Loop CAB requirements, 3-Year TCO CapEx/OpEx matrices, and Strategic SWOT. |
| **[Open Finance Domain Automation Line](x_bank-core/9_opf_microservices_automation_line_v3.md)** | Agent6-Agent10 automation, ACL/Mediator bridge, business architecture, DevSecOps, data lifecycle, and SRE release patterns for the OPF domain specialization. |
| **[Agent RACI & Tech Stack](x_bank-core/10_agent_raci_tech_stack_v3.md)** | Bank-IT RACI matrix, agent technology stack, knowledge skills, buzzwords, and cross-agent guardrails. |
| **[Enterprise Context Architecture Diagram](x_bank-core/enterprise_context_architecture_v3.puml)** | PlantUML source and rendered PNG/SVG for the decoupled context pre-flight: enterprise sources, registry, profile, policy, provenance, AgentHarness, and evidence pack. |
| **[ECA ADM Agent Map](x_bank-core/eca_adm_agent_context_map_v3.puml)** | PlantUML source and rendered PNG/SVG mapping TOGAF ADM phases to Agent-FTE accountability, context dimensions, ECA gates, and evidence flow. |
| **[Enterprise Context Architecture Research](x_bank-core/11_enterprise_context_architecture_research_v3.md)** | Research and operating model for ECA as a decoupled context layer across TOGAF ADM, Enterprise AI, context requirements, and the Agent1-Agent10 workflow. |
| **[ECA Acceptance Criteria and Rollout Verification](x_bank-core/12_eca_acceptance_and_rollout_v3.md)** | End-to-end acceptance scenarios, release gates, rollout checklist, test scaffolding map, and known implementation gaps for ECA adoption. |
| **[AI Economics and Agent Economy](x_bank-core/13_ai_economics_and_agent_economy_v3.md)** | Token/cost estimation, budget gates, prompt optimizer SPOF decision, model cascade economics, ROI signals, and implementation roadmap. |
| **[Twelve-Factor, Clean Code, and JVM Resilience Review](x_bank-core/14_twelve_factor_clean_code_jvm_resilience_v3.md)** | Review verdict and hardening plan for Twelve-Factor configuration/logs, clean architecture fit, design patterns, and JVM high-load resilience. |
| **[Agent-FTE Operating Model Diagram](x_bank-core/agent_fte_operating_model_v3.puml)** | PlantUML source and rendered PNG/SVG describing agent employment, gates, human accountability, and CEC return model. |
| **[Agent Economy and ROI Diagram](x_bank-core/agent_economics_roi_v3.puml)** | PlantUML source and rendered PNG/SVG describing token estimation, model routing, budget blocks, ledger attribution, and ROI feedback. |
| **[Agent ROI Scorecard Diagram](x_bank-core/agent_roi_scorecard_v3.puml)** | PlantUML source and rendered PNG/SVG describing the CEC scorecard path from Jira work item to economy ledger and ROI. |
| **[Agent Skill Gates Diagram](x_bank-core/agent_skill_gates_v3.puml)** | PlantUML source and rendered PNG/SVG describing skill-pack promotion, benchmarks, threat review, economy review, canary rollout, and rollback. |
| **[Agent Skill Promotion Spine Diagram](x_bank-core/agent_skill_promotion_spine_v3.puml)** | PlantUML source and rendered PNG/SVG describing the deck-ready skill-promotion path from sources to canary and rollback. |
| **[Technology Control Spine Diagram](x_bank-core/technology_control_spine_v3.puml)** | PlantUML source and rendered PNG/SVG describing the compact ECA -> harness -> economy gate -> model route -> tools -> evidence path. |
