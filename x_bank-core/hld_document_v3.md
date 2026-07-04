High-Level Design (HLD) Document - X_Bank Agent-Native Architecture Framework
Document Identifier: RB-EAF-2026-HLD Classification: RESTRICTED - ENTERPRISE ARCHITECTURE Target Audience: CAB/ARB Board, Solutions Architects, DevSecOps Leads Version: 1.0


## 1. Executive Summary & Core Philosophy
**Mission**: Automate E2E SDLC design, regulatory review, and code reconciliation under CBUAE, PCI-DSS, and GDPR standards.
### 1.1 The Harness Engineering Principle
**Agent = Model + Harness + Bounded Specialization**
LLMs act as stateless compute, secured by Kong, Kafka, and PostgreSQL.
### 1.2 The LFI-Sandwich Architecture Tiers
	•	The Upper Layer: Business and product requirements established in Confluence and Jira.
	•	The Context Pre-flight Layer: Enterprise Context Architecture (ECA) converts Jira, Confluence, CMDB, Nebras, FINOS, policy, and telemetry sources into governed Context Profiles before agent execution.
	•	The Middle Layer: Logical design and low-level specifications aligned with the BIAN framework.
	•	The Lower Layer: Comprehensive post-processing compliance validation, automated remediation, and code auditing.



### 1.3 Deployment Tiers & Network Flow Matrix

| Tier Zone | Network Placement | Core Technologies | Function |
| :--- | :--- | :--- | :--- |
| **Ingestion Edge** | DMZ (Public facing) | Kong Gateway, Security LLM | Validates JWTs, intercepts Prompt Injections via Streaming DLP. |
| **Context Pre-flight** | Private VPC / Enterprise Data Zone | Context Requirements Registry, Context Profile Assembler, Policy Engine, Provenance Store | Normalizes enterprise sources into approved, task-scoped Context Profiles and records Context Evidence Packs. |
| **Orchestration Core** | Private VPC | Temporal Enterprise, AWS MSK | Maintains distributed transaction state and async worker events. |
| **Secure Compute** | EKS GPU Nodes | vLLM (LLaMA-3), gVisor/WasmEdge | Executes strict, sandboxed LLM generations isolated from internet. |
| **Distributed Data & Cache** | Active-Active StatefulSets | HA PostgreSQL (`pgvector`), HA Redis | Caches semantic similarities to bypass LLM inference (TTFT mitigation). Clustered for active-active multi-zone redundancy. |


## 2. System Context (C4 Level 1)
The System Context diagram describes how the Cognitive Orchestration Harness interacts with users (Architects, CISO, SREs), external enterprise systems, and the decoupled ECA context pre-flight layer. Enterprise sources do not flow directly into agent prompts. They are first classified, policy-checked, provenance-stamped, and assembled into an approved Context Profile.
2.1 Context Diagram
	•	Source PUML File: c4_context_v3.puml
	•	Rendered Diagram: c4_context_v3.svg

![C4 Context Diagram](c4_context_v3.svg)

[Enterprise Architect] ────► [Confluence (Approved PRDs)] ────► [Jira Backlog] ───► [Jama Traceability]

         │                                                            │

         └────────────────────────────────────────────────────────────┼──────────┐

                                                                      ▼          ▼

[Compliance/CISO] ◄───────────────────────────────────────► [Cognitive Orchestration Harness]

                                                                      │

                                                                      ▼

[DevOps / SRE] ◄────────────────────────────────────────── [GitHub / ArgoCD GitOps]

2.2 Enterprise Context Architecture Pre-flight
	•	Source PUML File: enterprise_context_architecture_v3.puml
	•	Rendered Diagram: enterprise_context_architecture_v3.svg

![Enterprise Context Architecture Diagram](enterprise_context_architecture_v3.svg)

ECA is a separate context layer that sits between enterprise sources and the managed harness. It owns the Context Requirements Registry, Context Profile assembly, policy/provenance gate, and Context Evidence Pack. The `AgentHarness` consumes the approved Context Profile as bounded task input, while `ObservabilityLifecycleHooks`, Agent4 approvals, Agent5 quality checks, and Agent7/8/9 outputs enrich the evidence pack after execution.


## 3. Container Architecture (C4 Level 2)
The Container diagram decomposes the Cognitive Orchestration Harness into its core container modules, event buses, databases, localized LLM compute engines, and the ECA pre-flight boundary that feeds governed context into the harness.
3.1 Container Diagram
	•	Source PUML File: c4_container_v3.puml
	•	Rendered Diagram: c4_container_v3.svg

![C4 Container Diagram](c4_container_v3.svg)
3.2 Containers Description
	•	Agent Harness Core (Managed Harness): A generic orchestration runtime (`AgentHarness.java`) that drives autonomous execution via dynamic sequencing.
	•	Enterprise Context Architecture (ECA): A decoupled context boundary that converts enterprise source data into task-scoped Context Profiles and receives Context Evidence Packs after harness execution.
	•	Memory & Configuration Management: Cross-session `PersistentMemoryManager` and API-level `ConfigurationManager` to hot-swap logic.
	•	Tool Domains (Ingestion, Topology, Compliance, Governance, Quality): Formerly rigid agents, these are now dynamically callable toolsets (e.g., Jira polling, CMDB querying, `pgvector` rule evaluation).
	•	OPF Automation Line (Agent6-Agent10): Dynamic ToolDefinitions that close the Agent-FTE to ACL/Mediator gap. Agent10 establishes business capability, Nebras/API Hub alignment, Envoy-style gateway posture, and FINOS traceability. Agent6 designs OPF microservice HLD/LLD, ACL mappings, mediator/outbox contracts, Silver Copies, and JVM guidance. Agent7 creates DevSecOps evidence gates. Agent8 validates regulated LFI data lifecycle, ABAC/provenance, and projection/indexing controls. Agent9 produces SLOs, JVM tuning, SRE-agent runbooks, HLD T-shirt sizing, and next-release Jira add-ons.
	•	OPF ACL / Mediator Layer: A ports/adapters boundary that translates harness outputs into canonical OPF commands and downstream mediator events without direct cross-service database coupling.
	•	RestLlmProvider: A lightweight, provider-agnostic HTTP client integrating with local vLLM or remote models.
	•	Apache Kafka (AWS MSK): The decoupled messaging backbone routing event streams.
	•	Sovereign LLM (vLLM): Private, localized LLaMA-3-70B compute engine running on AWS EKS GPU nodes inside our trust boundary.


## 4. Component Architecture - Agent 3
The Component diagram models the internal Spring Boot and pgvector components of our regulatory gate (Agent 3).
4.1 Component Diagram
	•	Source PUML File: c4_component_v3.puml

![C4 Component Diagram](c4_component_v3.svg)

	•	Rendered Diagram: c4_component_v3.svg
4.2 Component Descriptions
	•	Kafka Consumer: Consumes LLD schemas from the lld-generation-topic topic.
	•	Vector Rule Scanner: Performs cosine-similarity searches against the pgvector active rules database.
	•	Regulatory Validator Core: Orchestrates evaluations and coordinates decisions (Remediate, Hard-Stop, Pass).
	•	Log Sanitizer Remediator: Programmatically injects sanitization dependency libraries into microservice builds.
	•	Compliance Hard-Stop Manager: Halts CI/CD pipelines and locks target ArgoCD branches upon critical violations.
	•	TRA Report Generator: Automatically generates PDF Targeted Risk Analysis reports.
	•	Kafka Publisher: Emits final decisions and alerts to the compliance-alerts topic.


5. Master Data Tier Schemas (PostgreSQL)
5.1 Account Service Schema
```sql
CREATE TABLE tbl_accounts (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    account_number VARCHAR(34) UNIQUE NOT NULL, -- IBAN Format

    balance NUMERIC(18,2) NOT NULL DEFAULT 0.00,

    customer_id UUID NOT NULL,

    currency VARCHAR(3) NOT NULL,

    status VARCHAR(10) NOT NULL CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CLOSED'))

);
```
5.2 Card Service Schema (PCI-DSS v4 Isolated CDE)
```sql
CREATE TABLE tbl_cards (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    card_token VARCHAR(64) UNIQUE NOT NULL, -- SHA-256 Masked PAN representation

    expiry_date VARCHAR(5) NOT NULL, -- MM/YY

    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',

    credit_limit NUMERIC(15,2) NOT NULL DEFAULT 0.00

);
```


6. Dynamic Ralph Workflow Sequence
The system orchestrates intent via the Temporal worker pattern, adhering to the Ralph Architecture's iterative loop with isolated state. Every task begins with ECA context pre-flight: enterprise sources are resolved into a Context Profile, the profile is delivered to the `AgentHarness`, and execution results are written back as a Context Evidence Pack.
*For the exhaustive step-by-step API call trace, please refer to the [Temporal Workflow Sequence Diagram](sequence_temporal_workflow_v3.puml).*

![Sequence Diagram](sequence_temporal_workflow_v3.svg)

## 7. OPF Microservices Automation Line
The detailed Agent6-Agent10 boundary matrix, pattern skillset, ACL/Mediator contract rules, HITL controls, business architecture handoff, data lifecycle rules, HLD T-shirt sizing, and operational excellence rules are maintained in [Part 9: OPF Microservices Automation Line](9_opf_microservices_automation_line_v3.md).
