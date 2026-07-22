# Part 1: System Codex - EA-Agentive-Platform Architecture
## 1.1 Architecture Equation

EA-Agentive-Platform v3 establishes a simple operating model:

`Agent = Model Profile + Managed Harness + Bounded Skill + Governed Context`

- Model profile: replaceable compute selected by capability, quality, benchmark, economy, latency, and context-window fit.
- Managed harness: the controlled execution loop for tools, memory, model routing, budget gates, traceability, and stop conditions.
- Bounded skill: the Agent-FTE role, approved tool contract, skill pack, RACI owner, and evidence duty.
- Governed context: the ECA `ContextProfile` that defines allowed sources, classification, freshness, trust score, policy, and provenance.

### 1.1A Enterprise Context Architecture Doctrine
Enterprise Context Architecture (ECA) is the context control plane for the EA-Agentive-Platform agent-native system. It adds a mandatory governed-context layer to the agent equation:

`Agent = Model Profile + Managed Harness + Bounded Skill + Governed Enterprise Context`

**ECA Vision**: every agent decision is grounded in the right governed enterprise context, making AI-generated architecture explainable, auditable, regulator-ready, and aligned to business intent.

**ECA Mission**: transform approved enterprise sources into minimal, trusted, policy-enforced `ContextProfile` packages and attach `ContextEvidencePack` proof to every material output.

ECA is not an optional RAG library. It is the architecture discipline that decides which context an agent is allowed to see, reason over, write to memory, cite in evidence, or use for external side effects. The canonical ECA definitions, operating model, and research rationale are maintained in [Part 11: Enterprise Context Architecture Research](11_enterprise_context_architecture_research_v3.md).

Core ECA principles for the harness:
- Agents act on named business intent, not generic document retrieval.
- Agents receive the minimum approved `ContextProfile` needed for the task.
- Every source must have authority, owner, classification, freshness, trust score, and provenance.
- Context use is enforced through policy at retrieval, prompt, tool-call, memory-write, gateway, and HITL boundaries.
- Generated artifacts carry a `ContextEvidencePack` that links the output to source context, approvals, policy decisions, and model/tool activity.
- Context drift, policy change, or contract change triggers revalidation of derived artifacts.

Canonical ECA runtime artifacts:

| Artifact | System Codex Meaning |
| :--- | :--- |
| `ContextRequirement` | A traceable statement of the context needed for a business intent, agent task, architecture decision, or control decision. |
| `ContextProfile` | A task-scoped, approved, minimal context package injected into an agent invocation or human decision workflow. |
| `ContextContract` | A machine-readable agreement describing allowed context sources, owners, schema/vocabulary, policies, freshness, trust thresholds, retention, and evidence obligations. |
| `ContextEvidencePack` | The audit packet attached to generated outputs, containing source links, lineage, policy decisions, approvals, model/tool run metadata, quality metrics, and exceptions. |
| `EnterpriseContextGraph` | The governed linked graph of business, information, technology, governance, integration, operational, and people/org context used for retrieval, reasoning, drift detection, and revalidation. |

ECA runtime decision rules:
- No `ContextRequirement` means no governed agent action.
- No authoritative source, classification, freshness, trust score, and provenance means no final architecture recommendation.
- Low-trust or conflicting context pauses the workflow for owner resolution, Agent4 approval, or CAB/ARB decision.
- Memory writes are denied unless the active `ContextContract` allows them and the payload is sanitized, classified, trust-scored, and provenance-linked.
- Tool calls and external side effects must remain inside the active `ContextProfile`, pass gateway/policy checks, and have a deterministic stop path.

## 1.2 Bounded Specialization (Agent Personas)
The ten agent personas are mapped directly to the bank's Bank-IT operating model and are strictly bounded by their role, allowed tools, memory scope, escalation path, stop conditions, and active `ContextProfile`. The detailed Bank-IT RACI, technology stack, knowledge skills, buzzwords, and cross-agent guardrails are maintained in [Part 10: Agent RACI, Tech Stack, and Skill Matrix](10_agent_raci_tech_stack_v3.md).

Agent Persona
Structural Tier
Focus & Responsibility
Agent 1: Ingestion & Context Collector
Squad Tier
Continuous ingestion of Jira backlog streams, extracting HLD/LLD specs from Confluence via SLMs, and mapping domain boundaries to the BIAN reference architecture.
Agent 2: Infrastructure & Topology
Squad Tier
Translates logical contexts into LLD schema definitions, maps active database topologies, and designs intent-driven workflow patterns.
Agent 3: Regulatory Compliance Gate
Guild Tier
Acts as the prompt-injection and DLP gate. Intercepts schemas, executes graceful degradation (circuit breakers) over vector embeddings (pgvector/Qdrant) containing CBUAE, PCI-DSS v4, and GDPR rules. Employs write-filters for Memory Banks.
Agent 4: HITL Governance Facilitator
Tribe Tier
Coordinates stakeholders via the Enterprise IdP based on role-based access controls (RBAC), managing mandatory Human-in-the-Loop approval workflows.
Agent 5: Architecture Quality Auditor
Chapter Tier
Performs Semantic Triangle checks on running code and tracks Workload Amplification metrics via Autonomous Platform Automation (APA).
Agent 10: Business Architect
Business Architecture Tier
Maps OPF initiatives to business capability, Nebras/API Hub/LFI flows, Envoy-style gateway posture, FINOS traceability, and HLD handoffs.
Agent 6: Open Finance Microservices Architect
Center of Excellence Tier
Creates OPF microservice HLD/LLD, ACL mappings, mediator/outbox contracts, Silver Copies, JVM guidance, and resilience controls.
Agent 7: FullStack DevSecOps Engineer
Platform Tier
Creates brand-agnostic security evidence, release gates, deployment controls, SBOM/provenance, IaC/container/API checks, and GitOps handoff.
Agent 8: DATA Architect
Data Governance Tier
Defines regulated LFI data contracts, lifecycle, consent, field-level provenance, retention, Silver Copy projection, and indexing controls.
Agent 9: SRE Reviewer
Reliability Tier
Defines SLOs, error budgets, SRE-agent runbooks, JVM/runtime tuning, Nebras HLD T-shirt sizing, and next-release reliability backlog.

## 1.3 Master Architectural Artifact Index
All system behaviors, boundaries, and fallbacks are documented in our verified PlantUML files, which serve as the definitive design boundaries:
- **C4 System Context**: [c4_context_v3.puml](c4_context_v3.puml)

![C4 Context Diagram](c4_context_v3.svg)

- **C4 Container**: [c4_container_v3.puml](c4_container_v3.puml)

![C4 Container Diagram](c4_container_v3.svg)

- **ECA ADM Agent Map**: [eca_adm_agent_context_map_v3.puml](eca_adm_agent_context_map_v3.puml)

![ECA ADM Agent Map](eca_adm_agent_context_map_v3.svg)

- **C4 Component (Agent 3)**: [c4_component_v3.puml](c4_component_v3.puml)

![C4 Component Diagram](c4_component_v3.svg)

- **Temporal Workflow (Sequence)**: [sequence_temporal_workflow_v3.puml](sequence_temporal_workflow_v3.puml)

![Sequence Diagram](sequence_temporal_workflow_v3.svg)

- **deterministic compliance breaker (State)**: [state_deterministic_fallback_v3.puml](state_deterministic_fallback_v3.puml)

![State Diagram](state_deterministic_fallback_v3.svg)

- **Agent-FTE Operating Model**: [agent_fte_operating_model_v3.puml](agent_fte_operating_model_v3.puml)

![Agent-FTE Operating Model](agent_fte_operating_model_v3.svg)

- **Agent Economy and ROI Control Loop**: [agent_economics_roi_v3.puml](agent_economics_roi_v3.puml)

![Agent Economy and ROI Diagram](agent_economics_roi_v3.svg)

- **Agent ROI Scorecard**: [agent_roi_scorecard_v3.puml](agent_roi_scorecard_v3.puml)

![Agent ROI Scorecard](agent_roi_scorecard_v3.svg)

- **Agent Skill Improvement Gates**: [agent_skill_gates_v3.puml](agent_skill_gates_v3.puml)

![Agent Skill Gates Diagram](agent_skill_gates_v3.svg)

- **Agent Skill Promotion Spine**: [agent_skill_promotion_spine_v3.puml](agent_skill_promotion_spine_v3.puml)

![Agent Skill Promotion Spine](agent_skill_promotion_spine_v3.svg)

- **Technology Control Spine**: [technology_control_spine_v3.puml](technology_control_spine_v3.puml)

![Technology Control Spine](technology_control_spine_v3.svg)
