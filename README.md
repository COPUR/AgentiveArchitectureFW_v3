# X_Bank Agent-Native Architecture Framework (Version 3.0)

<p align="center">
  <img src="https://img.shields.io/badge/Architecture-TOGAF_ADM-blue" />
  <img src="https://img.shields.io/badge/Engine-Java%20%7C%20Spring_Boot-green" />
  <img src="https://img.shields.io/badge/Compliance-CBUAE_3%2F2025%20%7C%20PCI__DSS_v4-red" />
  <img src="https://img.shields.io/badge/AI-Agentive%20Multi--Agent-purple" />
</p>

Welcome to the **X_Bank Agent-Native Architecture Framework**, a production-grade, highly governed, autonomous architectural system. This repository maps the implementation of an AI-driven Software Development Life Cycle (SDLC), utilizing specialized autonomous agents to ingest product requirements, map logical topologies, enforce strict regulatory guardrails, and generate deployment artifacts.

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

![C4 Context Diagram](x_bank-core/c4_context_v3.svg)

This ensures that the AI cannot hallucinate outside of strict regulatory boundaries, specifically conforming to:
- **CBUAE Circular 3/2025 (Open Finance)**
- **PCI-DSS v4 (Cardholder Data Environments)**
- **GDPR (Data Privacy & PII)**
- **FAPI2 (Financial-grade API Security)**

---

## 🤖 The Dynamic Tool Domains
Previously, the E2E execution was decoupled into 5 rigid sequential agents. Under the new Managed Harness pattern, these are now **Dynamic Tool Domains**. The central `AgentHarness` autonomously selects tools from these domains based on the current isolated task:

![C4 Harness Manager Diagram](x_bank-core/c4_harness_manager_v3.svg)

1. **Ingestion Tools**: Parses Jira/Confluence webhooks to extract structured BIAN boundaries.
2. **Topology Tools (`VectorSearchService`, `AlfabetClient`)**: Queries live CMDB APIs and vector databases to synthesize low-level designs.
3. **Compliance Tools**: Intercepts designs, auditing against `pgvector` rules. Acts as a Cognitive Circuit Breaker.
4. **Governance Tools (`JiraConnector`)**: Manages RBAC and creates tickets for Human-in-the-Loop (HITL) CAB approvals.
5. **Quality Tools**: Calculates DORA metrics and tracks Workload Amplification via Semantic Triangle checks.

---

### 🚀 Java Spring Boot Orchestration
The Cognitive Harness is now fully codified in Java, utilizing dynamic sequencing:
- **`OpenFinanceWorkflowImpl.java`**: Temporal event-loop driving the iterative Ralph task execution.
- **`AgentHarness.java`**: The core control layer executing dynamic tool-calling via `RestLlmProvider`.
- **`ObservabilityLifecycleHooks.java`**: Injects `TraceLogger` and `TokenTracker` around every tool execution.

### 📊 Strategic SWOT Analysis
Please refer to the [`x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md`](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md) document for the **3-Year TCO CapEx/OpEx breakdown** and the strategic Agentive SWOT Analysis (mitigating GPU hardware costs and TTFT constraints).

![Strategic SWOT Analysis](x_bank-core/swot_analysis.svg)


## 🏗 Enterprise Technology Stack
This repository defines the following enterprise infrastructure:
- **Java / Spring Boot**: The core runtime for the Cognitive Orchestration Harness, organized into a **Hexagonal (Ports & Adapters)** Domain-Driven Design.
- **Kong Agent Gateway**: The ingress routing layer, embedded with a **Security LLM** to block prompt injections before they reach the orchestration layer.
- **Temporal & Kafka (MSK)**: The stateful multi-agent workflow engine orchestrating deterministic event loops between the agents.
- **Distributed Cache & Data**: An active-active clustered `Redis` for semantic vector caching and a replicated High-Availability `pgvector` PostgreSQL instance for state retention.
- **Kubernetes & OpenShift**: Workloads are deployed with strict `podAntiAffinity` for active-active redundancy and rolling updates.
- **gVisor / WasmEdge**: The WebAssembly (WASM) execution environment providing strict memory sandboxing for the agents.

---

## 📂 Code Directory Tree
The active repository follows a standard Maven/Spring Boot layout under `src/main/java/com/xbank/harness/` with containerized dependencies in `compose.yaml` and OpenShift/Kubernetes manifests under `infrastructure/k8s/`:

```text
AgentiveArchitectureFW_v3/
├── src/main/java/com/xbank/harness/
│   ├── Application.java                        # Spring Boot entry point
│   ├── agents/                                 # Tool connectors & quarantined legacy reference agents
│   │   └── tools/                              # AlfabetClient, ConfluenceConnector, JiraConnector, VectorSearchService
│   ├── compliance/                             # ComplianceUseCase, ComplianceService, RegulatoryRuleEntity/Repository, VectorRuleAdapter
│   ├── config/                                 # CacheConfig, RequiredRuntimeConfigValidator, SecurityConfig (FAPI2 DPoP/mTLS)
│   ├── core/                                   # AgentHarness, RestLlmProvider, ObservabilityLifecycleHooks, PersistentMemoryManager, MemoryEncryptionCodec, MemoryTrustScorer
│   ├── evaluation/                             # TriangleValidator, QualityGates, TraReport
│   ├── governance/                             # GovernanceUseCase, GovernanceService
│   ├── ingestion/                              # IngestionUseCase, IngestionService, Requirement
│   ├── observability/                          # TokenTracker, TraceLogger, DebtCalculator
│   ├── orchestration/                          # IntentListener, OpenFinanceWorkflowImpl, TemporalConfig, KafkaConfig, AccountBalanceController, CardAuthorizationController, HealthController
│   ├── prompts/                                # Registry, Templates
│   ├── quality/                                # QualityUseCase, QualityService
│   ├── security/                               # PiiMaskerFilter, LogSanitizer, CdeVerifier (DPoP/mTLS/CDE), PomRemediator
│   ├── services/                               # Deprecated legacy workflow/service reference classes (quarantined)
│   └── topology/                               # TopologyUseCase, TopologyService
├── src/main/resources/db/migration/            # Flyway V1–V4 migrations (regulatory_rules, accounts, CDE cards, audit/TRA)
├── infrastructure/k8s/                         # Active-Active OpenShift / Kubernetes manifests (xbank-agentive)
│   ├── 00-namespace.yaml
│   ├── 01-deployment.yaml                      # PodAntiAffinity + probes + postgres-credentials Secret ref
│   ├── 02-service.yaml
│   ├── 03-route.yaml
│   ├── 04-redis-ha.yaml                        # StatefulSet for Distributed Cache (pinned redis:7.2.5-alpine)
│   ├── 04a-redis-headless.yaml                 # Headless Service for Redis StatefulSet
│   ├── 05-postgres-ha.yaml                     # StatefulSet for PostgreSQL pgvector (pinned pgvector/pgvector:pg16)
│   ├── 05a-postgres-headless.yaml              # Headless Service for PostgreSQL StatefulSet
│   └── 06-network-policy.yaml                  # Default-deny & service-scoped NetworkPolicies
├── Dockerfile                                  # Non-root multi-stage Java 26 JVM / Java 21 bytecode image
├── x_bank-core/                                # BDAT & TOGAF ADM specs, C4/Sequence/State/ADM PlantUML & renders
├── docs/togaf_adm_cycle_review_v3.md           # Full TOGAF 10 ADM Cycle Review & Reality Matrix
├── scripts/validate-diagrams.sh                # PlantUML validation hook
├── compose.yaml                                # Local Redpanda (Kafka), Redis, PostgreSQL pgvector
├── BACKLOG.md                                  # TOGAF ADM Phase A-H Product Backlog
├── TODO.md                                     # Prioritized P0-P3 Engineering Checklist
└── pom.xml                                     # Maven Java 26 build configuration
```

*Note: Real `pgvector` embeddings in `VectorRuleAdapter` (`EAF-US-012`), externalized `AgentConfiguration` (`EAF-US-017`), anonymized DORA rollup (`EAF-US-024`), and Spring Boot `4.1.x` upgrade (`EAF-US-025`) remain tracked in [BACKLOG.md](BACKLOG.md).*

---

## 🚀 Getting Started

### 1. Prerequisites
- **Java 26 JVM / Maven 3.9+** (Java 21 bytecode target under Spring Boot 3.2.3, with ByteBuddy `1.17.5` and JaCoCo `0.8.15`)
- **Docker & Docker Compose** (For testing local Kafka-compatible Redpanda, Redis, and PostgreSQL pgvector)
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

For OpenShift/Kubernetes deployments, create the `postgres-credentials` Secret outside Git and apply it before `01-deployment.yaml` and `05-postgres-ha.yaml`.

---

## 📖 Core Architecture & Governance Specifications
This repository tracks Single-Source-of-Truth blueprints under `x_bank-core/`, [`docs/togaf_adm_cycle_review_v3.md`](docs/togaf_adm_cycle_review_v3.md), [`BACKLOG.md`](BACKLOG.md), and [`TODO.md`](TODO.md):

![TOGAF ADM Cycle](x_bank-core/togaf_adm_cycle_v3.svg)

| Specification | Core Contents |
| :--- | :--- |
| **[TOGAF 10 ADM Cycle Review](docs/togaf_adm_cycle_review_v3.md)** | Preliminary + Phases A–H assessment, BDAT traceability, and Implemented vs Planned matrix. |
| **[Product Backlog](BACKLOG.md)** | TOGAF ADM Phase-aligned Epics (`EAF-EPIC-01`..`08`) and User Stories (`EAF-US-001`..`024`). |
| **[Prioritized TODOs](TODO.md)** | Actionable P0–P3 engineering and security hardening checklist. |
| **[System Codex](x_bank-core/1_system_codex_v3.md)** | Agent Persona matrices, AI-Native Pillars, and Deterministic Circuit Breaker boundaries. |
| **[High Level Design (HLD)](x_bank-core/hld_document_v3.md)** | C4 Context/Container models, Network Flow paths, and Deployment Tier architectures. |
| **[Low Level Design (LLD)](x_bank-core/lld_document_v3.md)** | Temporal Sequence Workflows, Component Technology matrices, and DB Data Dictionaries. |
| **[Enterprise Governance](x_bank-core/8_togaf_agile_radar_and_enterprise_governance_v3.md)** | Human-in-the-Loop CAB requirements, TOGAF ADM Sprint mapping, 3-Year TCO CapEx/OpEx matrices, and Strategic SWOT. |
