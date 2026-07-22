# High-Level Design - EA-Agentive-Platform v3

Document identifier: EA-AF-2026-HLD  
Classification: Restricted - Enterprise Architecture  
Target audience: CEC/CIO, CAB/ARB, lead architects, DevSecOps, SRE  
Version: 1.1  
Last updated: 2026-07-05

## 1. Executive Summary

EA-Agentive-Platform v3 turns approved enterprise context into governed Agent-FTE work and returns audit-ready evidence, cost attribution, risk posture, and architecture decisions by work item.

Mission: industrialize architecture delivery without losing human accountability. The platform supports SDLC design, regulatory review, code reconciliation, evidence generation, and architecture governance under banking-grade controls.

### 1.1 Architecture Equation

`Agent = Model Profile + Managed Harness + Bounded Skill + Governed Context`

Models are replaceable compute choices. The durable control asset is the managed harness, ECA context profile, skill registry, policy/economy gates, evidence ledger, and human RACI model.

### 1.2 The LFI-Sandwich Architecture Tiers

- Upper layer: business and product requirements established in Confluence and Jira.
- Context pre-flight: ECA converts Jira, Confluence, CMDB, Nebras, FINOS, policy, and telemetry sources into governed `ContextProfile` objects.
- Execution layer: the managed harness executes bounded tasks through model-agnostic routing and approved tool domains.
- Assurance layer: compliance validation, evidence generation, code reconciliation, and human approval gates.


### 1.3 CEC Agent-FTE Employment and ROI Model
The platform employs Agent-FTEs as governed digital workers. They do not replace accountable leaders, product owners, risk owners, architects, or CAB/ARB. They convert approved enterprise context into architecture outputs under explicit gates: context, skill, economy, HITL, and evidence.

![Agent-FTE Operating Model](agent_fte_operating_model_v3.svg)

The executive value case is measured by governed outcomes: cost per accepted ADR, cost per completed HLD/LLD package, cost per evidence pack, risk avoided before implementation, evidence reuse, and architecture-cycle compression. Raw token savings are useful, but they are not the main ROI story.

![Agent Economy and ROI Diagram](agent_economics_roi_v3.svg)

### 1.4 Deployment Tiers & Network Flow Matrix

| Tier Zone | Network Placement | Core Technologies | Function |
| :--- | :--- | :--- | :--- |
| **Ingestion Edge** | DMZ / controlled ingress | Kong Gateway, policy, prompt-injection, and DLP controls | Validates JWTs, inspects prompt injection, and enforces DLP before workflow execution. |
| **Context Pre-flight** | Private VPC / Enterprise Data Zone | Context Requirements Registry, Context Profile Assembler, Policy Engine, Provenance Store | Normalizes enterprise sources into approved, task-scoped Context Profiles and records Context Evidence Packs. |
| **Orchestration Core** | Private VPC | Temporal Enterprise, AWS MSK | Maintains distributed transaction state and async worker events. |
| **Secure Compute** | EKS GPU Nodes | Managed Agent Harness, vLLM / compatible model endpoints, gVisor/WasmEdge | Executes strict, sandboxed agent tasks and model calls isolated from internet where required. |
| **Distributed Data & Cache** | Active-Active StatefulSets | HA PostgreSQL (`pgvector`), HA Redis | Caches semantic similarities to bypass LLM inference (TTFT mitigation). Clustered for active-active multi-zone redundancy. |


## 2. System Context (C4 Level 1)
The System Context diagram describes how the Managed Agent Harness interacts with users (Architects, CISO, SREs), external enterprise systems, and the decoupled ECA context pre-flight layer. Enterprise sources do not flow directly into agent prompts. They are first classified, policy-checked, provenance-stamped, and assembled into an approved Context Profile.
### 2.1 Context Diagram
- Source PUML File: c4_context_v3.puml
- Rendered Diagram: c4_context_v3.svg

![C4 Context Diagram](c4_context_v3.svg)

[Enterprise Architect] ────► [Confluence (Approved PRDs)] ────► [Jira Backlog] ───► [Jama Traceability]

         │                                                            │

         └────────────────────────────────────────────────────────────┼──────────┐

                                                                      ▼          ▼

[Compliance/CISO] ◄───────────────────────────────────────► [Managed Agent Harness]

                                                                      │

                                                                      ▼

[DevOps / SRE] ◄────────────────────────────────────────── [GitHub / ArgoCD GitOps]

### 2.2 Enterprise Context Architecture Pre-flight
- Source PUML File: enterprise_context_architecture_v3.puml
- Rendered Diagram: enterprise_context_architecture_v3.svg

![Enterprise Context Architecture Diagram](enterprise_context_architecture_v3.svg)

ECA is a separate context layer that sits between enterprise sources and the managed harness. It owns the Context Requirements Registry, Context Profile assembly, policy/provenance gate, and Context Evidence Pack. The `AgentHarness` consumes the approved Context Profile as bounded task input, while `ObservabilityLifecycleHooks`, Agent4 approvals, Agent5 quality checks, and Agent7/8/9 outputs enrich the evidence pack after execution.

### 2.3 ECA ADM Agent Map
- Source PUML File: eca_adm_agent_context_map_v3.puml
- Rendered Diagram: eca_adm_agent_context_map_v3.svg

![ECA ADM Agent Map](eca_adm_agent_context_map_v3.svg)

The ADM agent map shows how ECA influences every architecture phase. Agent10 and Agent4 establish intent, RACI, and risk appetite; Agent1 and Agent2 establish baseline context; Agent6-Agent9 produce target, option, delivery, data, DevSecOps, and SRE evidence; Agent3, Agent4, and Agent5 enforce compliance, governance, quality, and change control.


## 3. Container Architecture (C4 Level 2)
The Container diagram decomposes the Managed Agent Harness into its core container modules, event buses, databases, localized LLM compute engines, and the ECA pre-flight boundary that feeds governed context into the harness.
### 3.1 Container Diagram
- Source PUML File: c4_container_v3.puml
- Rendered Diagram: c4_container_v3.svg

![C4 Container Diagram](c4_container_v3.svg)
### 3.2 Container Descriptions

- Agent Harness Core (Managed Harness): A generic orchestration runtime (`AgentHarness.java`) that drives controlled execution via dynamic sequencing.
- Enterprise Context Architecture (ECA): A decoupled context boundary that converts enterprise source data into task-scoped Context Profiles and receives Context Evidence Packs after harness execution.
- Memory & Configuration Management: Cross-session `PersistentMemoryManager` and API-level `ConfigurationManager` to hot-swap logic.
- Tool Domains (Ingestion, Topology, Compliance, Governance, Quality): Formerly rigid agents, these are now dynamically callable toolsets (e.g., Jira polling, CMDB querying, `pgvector` rule evaluation).
- Open Finance Domain Automation Line (Agent6-Agent10): Dynamic ToolDefinitions that close the Agent-FTE to ACL/Mediator gap for the OPF domain specialization. Agent10 establishes business capability, Nebras/API Hub alignment, Envoy-style gateway posture, and FINOS traceability. Agent6 designs OPF microservice HLD/LLD, ACL mappings, mediator/outbox contracts, Silver Copies, and JVM guidance. Agent7 creates DevSecOps evidence gates. Agent8 validates regulated LFI data lifecycle, ABAC/provenance, and projection/indexing controls. Agent9 produces SLOs, JVM tuning, SRE-agent runbooks, HLD T-shirt sizing, and next-release Jira add-ons.
- OPF ACL / Mediator Layer: A ports/adapters boundary that translates harness outputs into canonical OPF commands and downstream mediator events without direct cross-service database coupling.
- LlmProvider + ModelSelector + ModelCatalog: A model-agnostic routing boundary that selects GPT, Claude, Gemini, local vLLM, or future profiles by required capability, quality, benchmark, economy, latency, and context-window fit.
- RestLlmProvider: A lightweight OpenAI-compatible HTTP adapter integrating with local vLLM, model gateways, or remote compatible endpoints.
- AI Economy Controls: `PromptContextCompiler`, `TokenEstimator`, `ModelSelector`, and `AiEconomyLedger` estimate token demand, route to an eligible model profile, block over-budget inference, and record cost by work item before spend escapes the harness.
- W3C Traceability: `traceparent`, `tracestate`, and epoch timestamps propagate through Kafka ingress, Temporal workflow, model calls, economy records, and evidence packs.
- Apache Kafka (AWS MSK): The decoupled messaging backbone routing event streams.
- Sovereign LLM (vLLM): Private, localized LLaMA-3-70B compute engine running on AWS EKS GPU nodes inside our trust boundary.

### 3.3 Managed Harness Component Diagram
- Source PUML File: c4_harness_manager_v3.puml
- Rendered Diagram: c4_harness_manager_v3.svg

![Managed Harness Component Diagram](c4_harness_manager_v3.svg)

The component view is the technical proof behind the CEC operating model. It shows that agent execution is not a free-form chat loop. `AgentHarness` compiles bounded context, estimates token demand, routes through a model-agnostic catalog, enforces economy policy, propagates W3C trace context, writes epoch-correlated economy events, and only then invokes the selected LLM provider.

### 3.4 Technology Control Spine
- Source PUML File: technology_control_spine_v3.puml
- Rendered Diagram: technology_control_spine_v3.svg

![Technology Control Spine](technology_control_spine_v3.svg)


## 4. Component Architecture - Agent 3
The Component diagram models the internal Spring Boot and pgvector components of our regulatory gate (Agent 3).
### 4.1 Component Diagram
- Source PUML File: c4_component_v3.puml

![C4 Component Diagram](c4_component_v3.svg)

- Rendered Diagram: c4_component_v3.svg
### 4.2 Component Descriptions
- Kafka Consumer: Consumes LLD schemas from the lld-generation-topic topic.
- Vector Rule Scanner: Performs cosine-similarity searches against the pgvector active rules database.
- Regulatory Validator Core: Orchestrates evaluations and coordinates decisions (Remediate, Hard-Stop, Pass).
- Log Sanitizer Remediator: Programmatically injects sanitization dependency libraries into microservice builds.
- Compliance Hard-Stop Manager: Halts CI/CD pipelines and locks target ArgoCD branches upon critical violations.
- TRA Report Generator: Automatically generates PDF Targeted Risk Analysis reports.
- Kafka Publisher: Emits final decisions and alerts to the compliance-alerts topic.


## 5. Master Data Tier Schemas (PostgreSQL)

### 5.1 Account Service Schema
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
### 5.2 Card Service Schema (PCI-DSS v4 Isolated CDE)
```sql
CREATE TABLE tbl_cards (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    card_token VARCHAR(64) UNIQUE NOT NULL, -- SHA-256 Masked PAN representation

    expiry_date VARCHAR(5) NOT NULL, -- MM/YY

    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',

    credit_limit NUMERIC(15,2) NOT NULL DEFAULT 0.00

);
```


6. Managed Harness Workflow Sequence
The system orchestrates intent via the Temporal worker pattern, adhering to the managed harness iterative loop with isolated state. Every task begins with ECA context pre-flight: enterprise sources are resolved into a Context Profile, the profile is delivered to the `AgentHarness`, and execution results are written back as a Context Evidence Pack.
*For the exhaustive step-by-step API call trace, please refer to the [Temporal Workflow Sequence Diagram](sequence_temporal_workflow_v3.puml).*

![Sequence Diagram](sequence_temporal_workflow_v3.svg)

## 7. Open Finance Domain Automation Line
The detailed Agent6-Agent10 boundary matrix, pattern skillset, ACL/Mediator contract rules, HITL controls, business architecture handoff, data lifecycle rules, HLD T-shirt sizing, and operational excellence rules are maintained in [Part 9: Open Finance Domain Automation Line](9_opf_microservices_automation_line_v3.md).

## 8. Agent Skill Promotion and HLD Hardening
Agent skill improvements are promoted like production architecture assets. A change to prompts, tool contracts, routing weights, pattern libraries, or acceptance thresholds requires offline evaluation, threat/policy review, economy review, Agent4/CAB approval, canary assignment, and rollback.

![Agent Skill Gates](agent_skill_gates_v3.svg)

| Area | Current v3 Position | Next Hardening Step |
| :--- | :--- | :--- |
| Model agnosticism | `LlmProvider`, `ModelCatalog`, and `ModelSelector` separate agent logic from GPT, Claude, Gemini, local vLLM, or future profiles. | Add native provider adapters and provider-native usage reconciliation behind the same contract. |
| Economy | Token/cost estimation, model routing, and in-memory economy ledger exist. | Persist ledger events and export metrics to Dynatrace or CloudWatch. |
| Traceability | W3C trace context and epoch timestamps are propagated in code and diagrams. | Add OpenTelemetry spans, trace sampling policy, and dashboard evidence packs. |
| Runtime resilience | Managed runtime baseline, structured logging, concurrent ledger queue, deterministic fallback, and budget blocks exist. | Add rate limits, bulkheads, persistent outbox, readiness/liveness probes, and load tests. |
| Governance | RACI, HITL, ECA Context Profiles, and skill promotion gates are documented. | Enforce skill registry and context-contract promotion through CI and CAB evidence workflows. |
