# X_Bank Agent-Native Architecture Framework (Version 3.0)

<p align="center">
  <img src="https://img.shields.io/badge/Architecture-TOGAF_ADM-blue" />
  <img src="https://img.shields.io/badge/Engine-Java%20%7C%20Spring_Boot-green" />
  <img src="https://img.shields.io/badge/Compliance-CBUAE_3%2F2025%20%7C%20PCI__DSS_v4-red" />
  <img src="https://img.shields.io/badge/AI-Agentive%20Multi--Agent-purple" />
</p>

Welcome to the **X_Bank Agent-Native Architecture Framework**, a production-grade, highly governed, autonomous architectural system. This repository maps the implementation of an AI-driven Software Development Life Cycle (SDLC), utilizing specialized autonomous agents to ingest product requirements, map logical topologies, enforce strict regulatory guardrails, and generate deployment artifacts. Version 3.0 also introduces **Enterprise Context Architecture (ECA)** as a decoupled context layer that prepares governed Context Profiles and Context Evidence Packs before the `AgentHarness` executes dynamic tools.

---

## 🏛 The Core Paradigm: Agent = Model + Harness

At X_Bank, we do not deploy raw Large Language Models (LLMs) into production. Instead, we adhere to the **LFI-Sandwich Architecture**, wrapping stateless LLM compute inside a highly secure and deterministic **Cognitive Orchestration Harness**. 

### The Three Layers of Agent Engineering
*   **Prompt Engineering**: This layer establishes the agent's identity and persona. It functions as the foundational instruction set that tells the agent who they are and how they should behave. 
*   **Context Engineering**: This layer manages memory and information efficiency. It utilizes techniques such as RAG (Retrieval-Augmented Generation), tool calling, and MCP to load relevant data and manage the context window effectively. 
*   **Harness Engineering**: This is an orchestration layer that moves beyond simple input/output. It creates a controlled environment for the agent, implementing strict rules, iterative loops, and step-by-step task management to ensure complex, long-duration projects are completed accurately. 

### Harnessing Layer Deep Dive: The Ralph Architecture & Managed Harness
This framework is built upon the primary example of successful harness engineering known as **The Ralph Architecture** and deployed using a **Managed Harness** pattern:
*   **Structured Requirements**: The process begins by generating a comprehensive product requirement document, which the `RequirementOrchestratorActivities` converts into structured JSON tasks.
*   **Iterative Looping**: Instead of a single-shot approach, the system enters a loop where it selects, executes, tests, and documents only one specific task at a time.
*   **Isolated State Management**: Each iteration provides the agent with a fresh, clean set of both prompts and context, preventing memory degradation.
*   **Managed Harness (Configuration-Driven)**: Instead of rigid logic, agents are dynamically configured via API payloads (`AgentConfiguration`). The Harness handles generic tool execution, cross-session memory (`PersistentMemoryManager`), and provider agnosticism (`RestLlmProvider`).

The equation is simple: **`Agent = Model + Managed Harness + Dynamic Tools`**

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

## 🤖 The Dynamic Tool Domains
Previously, the E2E execution was decoupled into 5 rigid sequential agents. Under the new Managed Harness pattern, these are now **Dynamic Tool Domains**. The central `AgentHarness` autonomously selects tools from these domains based on the current isolated task:

![C4 Harness Manager Diagram](x_bank-core/c4_harness_manager_v3.png)

1. **Ingestion Tools**: Parses Jira/Confluence webhooks to extract structured BIAN boundaries.
2. **Topology Tools (`VectorSearchService`, `AlfabetClient`)**: Queries live CMDB APIs and vector databases to synthesize low-level designs.
3. **Compliance Tools**: Intercepts designs, auditing against `pgvector` rules. Acts as a Cognitive Circuit Breaker.
4. **Governance Tools (`JiraConnector`)**: Manages RBAC and creates tickets for Human-in-the-Loop (HITL) CAB approvals.
5. **Quality Tools**: Calculates DORA metrics and tracks Workload Amplification via Semantic Triangle checks.
6. **Agent6 OPF Microservice Architecture Tools**: Designs OPF domain HLD/LLD boilerplate, ACL mappings, mediator commands, Silver Copies, and JVM/resilience guidance from Nebras and HITL estimates.
7. **Agent7 DevSecOps Tools**: Produces brand-agnostic DevSecOps evidence gates from HLD/LLD, technology stack, and CMDB deployment destination.
8. **Agent8 Data Architecture Tools**: Validates microservice data requirements against Jira/Confluence bibles and regulated LFI lifecycle controls using database-per-service, saga, CQRS, field-provenance, consent, and indexing patterns.
9. **Agent9 SRE Tools**: Reviews OPF LLDs with Agent7 evidence, Nebras operational data, and DORA metrics, then creates SLO, JVM, resilience, HLD T-shirt sizing, and next-release Jira add-ons.
10. **Agent10 Business Architecture Tools**: Maps Nebras API domains, TPP/API Hub/LFI flows, Envoy-style gateway policy, and FINOS business/domain/control standards into HLD inputs for Agents 6-9.

---

### 🚀 Java Spring Boot Orchestration
The Cognitive Harness is now fully codified in Java, utilizing dynamic sequencing:
- **`OpenFinanceWorkflowImpl.java`**: Temporal event-loop driving the iterative Ralph task execution.
- **`AgentHarness.java`**: The core control layer executing dynamic tool-calling via `RestLlmProvider`.
- **`ObservabilityLifecycleHooks.java`**: Injects `TraceLogger` and `TokenTracker` around every tool execution.

### 📊 Strategic SWOT Analysis
Please refer to the `x_bank-core/8_togaf_agile_radar...` document for the **3-Year TCO CapEx/OpEx breakdown** and the strategic Agentive SWOT Analysis (mitigating GPU hardware costs and TTFT constraints).


## 🏗 Enterprise Technology Stack
This repository defines the following enterprise infrastructure:
- **Java / Spring Boot**: The core runtime for the Cognitive Orchestration Harness, organized into a **Hexagonal (Ports & Adapters)** Domain-Driven Design.
- **Kong Agent Gateway**: The ingress routing layer, embedded with a **Security LLM** to block prompt injections before they reach the orchestration layer.
- **Enterprise Context Architecture (ECA)**: A decoupled context pre-flight layer that turns Jira, Confluence, CMDB, Nebras, FINOS, policy, and telemetry sources into approved Context Profiles before harness execution.
- **Temporal & Kafka (MSK)**: The stateful multi-agent workflow engine orchestrating deterministic event loops between the agents.
- **Distributed Cache & Data**: An active-active clustered `Redis` for semantic vector caching and a replicated High-Availability `pgvector` PostgreSQL instance for state retention.
- **Kubernetes & OpenShift**: Workloads are deployed with strict `podAntiAffinity` for active-active redundancy and rolling updates.
- **gVisor / WasmEdge**: The WebAssembly (WASM) execution environment providing strict memory sandboxing for the agents.

---

## 📂 Code Directory Tree
This repository models the standard Maven/Spring Boot project layout of our autonomous framework.

```text
x_bank-agent-native-architecture-framework-v3/
├── src/main/java/com/xbank/harness/
│   ├── ingestion/                          # Ingestion Domain Context (Agent 1)
│   ├── topology/                           # Topology Domain Context (Agent 2)
│   ├── compliance/                         # Compliance Domain Context (Agent 3)
│   ├── governance/                         # Governance Domain Context (Agent 4)
│   ├── quality/                            # Quality Domain Context (Agent 5)
│   ├── architecture/skillset/              # OPF design pattern skillset for Agent6-Agent10
│   ├── agents/tools/                       # Harness ToolDefinitions including Agent6-Agent10
│   ├── orchestration/                      # Stateful Temporal Workflow Orchestration
├── infrastructure/k8s/                     # Active-Active OpenShift manifests
│   ├── 00-namespace.yaml
│   ├── 01-deployment.yaml                  # Includes PodAntiAffinity
│   ├── 02-service.yaml
│   ├── 03-route.yaml
│   ├── 04-redis-ha.yaml                    # StatefulSet for Distributed Cache
│   └── 05-postgres-ha.yaml                 # StatefulSet for Distributed Data
├── data/                                   # Database Migrations
│   ├── migrations/                         # Flyway schemas
│   └── seed_regulations.sql                # Vector rules database seed values
├── scripts/                                # Maintenance & Pipeline Hooks
│   ├── SeedPgvector.java                   
│   ├── CmdbCdcListener.java                
│   └── Healthcheck.java                    
└── pom.xml                                 # Package dependencies
```

---

## 🚀 Getting Started

### 1. Prerequisites
- **Java 21 LTS / Maven**
- **Docker & Docker Compose** (For testing local Kafka and PostgreSQL pgvector)
- **Temporal Server** (Running locally or via Cloud)

### 2. Local Spin Up
You can launch the mock architectural environment locally.
```bash
# Export local database credentials used by application.yml
export XBANK_DB_USERNAME=xbank_admin
export XBANK_DB_PASSWORD=change-me-local-only

# Start the supporting infrastructure (Kafka, Redis Cache, PostgreSQL pgvector)
docker-compose up -d

# Build the Agentive Harness
mvn clean install

# Run the Application
mvn spring-boot:run
```

For OpenShift/Kubernetes deployments, create the `postgres-credentials` Secret outside Git and apply it before `01-deployment.yaml` and `05-postgres-ha.yaml`.

---

## 📖 Core Architecture & Governance Specifications
This repository enforces strict, single-source-of-truth documentation. All structural blueprints, C4 models, and state-machine fallbacks are maintained within the `x_bank-core/` directory and natively embed their rendered `.png` diagrams:

| Specification | Core Contents |
| :--- | :--- |
| **[System Codex](x_bank-core/1_system_codex_v3.md)** | Agent Persona matrices, AI-Native Pillars, and Deterministic Circuit Breaker boundaries. |
| **[High Level Design (HLD)](x_bank-core/hld_document_v3.md)** | C4 Context/Container models, Network Flow paths, and Deployment Tier architectures. |
| **[Low Level Design (LLD)](x_bank-core/lld_document_v3.md)** | Temporal Sequence Workflows, Component Technology matrices, and DB Data Dictionaries. |
| **[Enterprise Governance](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md)** | Human-in-the-Loop CAB requirements, 3-Year TCO CapEx/OpEx matrices, and Strategic SWOT. |
| **[OPF Automation Line](x_bank-core/9_opf_microservices_automation_line_v3.md)** | Agent6-Agent10 automation, ACL/Mediator bridge, business architecture, DevSecOps, data lifecycle, and SRE release patterns. |
| **[Agent RACI & Tech Stack](x_bank-core/10_agent_raci_tech_stack_v3.md)** | Bank-IT RACI matrix, agent technology stack, knowledge skills, buzzwords, and cross-agent guardrails. |
| **[Enterprise Context Architecture Diagram](x_bank-core/enterprise_context_architecture_v3.puml)** | PlantUML source and rendered PNG/SVG for the decoupled context pre-flight: enterprise sources, registry, profile, policy, provenance, AgentHarness, and evidence pack. |
| **[Enterprise Context Architecture Research](x_bank-core/11_enterprise_context_architecture_research_v3.md)** | Research and operating model for ECA as a decoupled context layer across TOGAF ADM, Enterprise AI, context requirements, and the Agent1-Agent10 workflow. |
| **[ECA Acceptance Criteria and Rollout Verification](x_bank-core/12_eca_acceptance_and_rollout_v3.md)** | End-to-end acceptance scenarios, release gates, rollout checklist, test scaffolding map, and known implementation gaps for ECA adoption. |
