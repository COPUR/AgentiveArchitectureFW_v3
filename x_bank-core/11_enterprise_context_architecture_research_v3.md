# Part 11: Enterprise Context Architecture Research

## 11.1 Executive Thesis

The attached diagram introduces **Enterprise Context Architecture (ECA)** as a cross-cutting architectural perspective for Enterprise AI. Its central claim is strong and useful for Bank-IT: **AI does not need more raw data first; it needs the right governed context.**

In this project, ECA should be treated as the missing architecture layer between business intent, enterprise information, platform systems, and agentic execution. It does not replace TOGAF ADM, and it is not an Agent-FTE or execution agent. It is a decoupled context layer that sits across every ADM phase and makes context explicit, reusable, governed, and measurable before the `AgentHarness` invokes model/tool loops.

For EA-Agentive-Platform, ECA becomes the architecture discipline that answers:

- Which business intent is the AI or agent acting on?
- Which information is authoritative, current, classified, and semantically understood?
- Which systems, APIs, services, and integration paths are allowed?
- Which controls, risks, policies, and human approvals apply?
- Which operational constraints, SLOs, SLAs, events, and incident signals change the answer?
- Which people, roles, capabilities, and ownership boundaries must be respected?

## 11.1.1 ECA Vision, Mission, and Principles

**ECA Vision**: every EA-Agentive-Platform AI, agent, and architecture decision is grounded in the right governed enterprise context, so autonomy is explainable, auditable, regulator-ready, and aligned to business intent.

**ECA Mission**: create and operate the enterprise context layer that converts approved business, information, technology, governance, integration, operational, and people/org signals into minimal, trusted, policy-enforced context products for TOGAF ADM and Agent1-Agent10 execution.

ECA principles:

- **Intent first**: context exists to support a named business intent, risk decision, architecture decision, or operational decision.
- **Minimum necessary context**: context must be bounded to the task and agent authority; more context is not automatically better context.
- **Authoritative source control**: source system, owner, freshness, lineage, and approval state determine whether context may be used.
- **Semantic consistency**: controlled vocabulary, BIAN/OPF mapping, Nebras/API Hub terms, FINOS vocabulary, and data contracts must be reconciled before generated artifacts become authoritative.
- **Policy enforcement at every context boundary**: retrieval, prompts, tool calls, memory reads/writes, exports, and side effects are subject to ABAC, DLP, regulatory, gateway, and HITL checks.
- **Provenance by default**: every context item and generated output carries source, transformation, model/tool run, policy decision, and approval traceability.
- **Freshness and expiry are design properties**: stale context is a risk condition, not a harmless documentation issue.
- **Human accountability remains explicit**: context can automate preparation and validation, but accountable owners approve regulated, risky, irreversible, or customer-facing decisions.
- **Operational context matters**: incidents, SLOs, capacity, Nebras load, DORA signals, and runtime drift can change architecture decisions.

## 11.1.2 Canonical ECA Definitions

These definitions are canonical for EA-Agentive-Platform V3 documentation and should be used consistently across strategy, business architecture, agent prompts, generated HLD/LLD artifacts, DevSecOps evidence, data contracts, and SRE reviews.

| Term | Canonical Definition | Required Governance Properties |
| :--- | :--- | :--- |
| `ContextRequirement` | A traceable statement of what enterprise context is required to support a business intent, agent task, architecture decision, compliance decision, or operational decision. It defines the needed context; it is not the context payload itself. | Business intent, context domain, authoritative owner, source system, classification, freshness SLO, validity window, trust threshold, semantic tags, usage policy, allowed consumers, provenance expectation, HITL rule. |
| `ContextProfile` | A task-specific, approved, minimal package of context assembled for a single agent invocation, workflow step, human decision, or generated artifact. It is the runtime context boundary. | Profile ID, linked context requirements, selected sources, exclusions, classifications, policy decisions, memory/tool scope, trust score, expiry, freshness status, HITL status, contract version. |
| `ContextContract` | A machine-readable agreement between context producers, platform controls, and context consumers that defines how a class of context may be sourced, transformed, retrieved, shown, written to memory, cited, retained, exported, and revalidated. | Owner, version, schema/vocabulary, source allow-list, classification rules, masking/export rules, retention, freshness SLOs, trust thresholds, allowed operations, evidence obligations, revalidation triggers, exception path. |
| `ContextEvidencePack` | An immutable audit packet attached to an AI-generated recommendation, HLD, LLD, control decision, deployment gate, or SRE review. It proves which context was used and why the output was allowed. | Context profile ID, contract version, source links or hashes, lineage, retrieval summary, policy decisions, approvals, model/tool metadata, quality metrics, exceptions, residual risks, revalidation triggers. |
| `EnterpriseContextGraph` | The governed linked representation of enterprise context across business, information, technology, governance, integration, operational, and people/org domains. It is a policy-controlled context graph, not a raw data lake. | Typed nodes and relationships, owner, source, classification, temporal validity, provenance, trust score, semantic vocabulary, policy labels, drift signals, evidence links, change events. |

## 11.1.3 ECA Decision Rules

- A governed agent task must start with at least one approved `ContextRequirement`; otherwise the workflow remains in discovery or intake.
- A `ContextProfile` must be assembled before an agent performs design, compliance assessment, data-contract generation, DevSecOps planning, SRE sizing, or external action.
- A context item without authoritative owner, source, classification, freshness status, trust score, and provenance cannot be used for final recommendations or regulator-facing evidence.
- The active `ContextContract` decides whether context can be retrieved, summarized, shown to a model, written to memory, exported, retained, or used for side effects.
- Sensitive context, including PII, CDE, regulated LFI data, confidential policy, and audit material, requires masking, ABAC/DLP checks, and HITL approval when mandated by policy.
- Conflicting context is resolved by authoritative source and owner; unresolved material conflicts pause the workflow for Agent4, CAB/ARB, data-owner, or CISO decision.
- Context below the required trust threshold can be used only for discovery; it cannot drive final architecture outputs, deployment gates, automated remediation, or external communication.
- Any change to a `ContextContract`, mandatory source, policy control, operational state, or business owner can invalidate the dependent `ContextProfile` and trigger revalidation of derived artifacts.
- Memory writes are denied unless the payload is sanitized, classified, trust-scored, provenance-linked, and explicitly allowed by the active contract.
- Tool calls and external side effects must stay inside the active `ContextProfile`, pass gateway and policy checks, attach a `ContextEvidencePack`, and retain a deterministic stop path.

## 11.2 Reading of the Attachment

The image positions ECA at the center of the TOGAF ADM cycle, connected to **Requirements Management**. The important architectural move is that requirements are no longer captured only as functional or non-functional statements. They also become **context requirements**.

The diagram identifies these ECA context domains:

| ECA Domain | Meaning in the Diagram | Bank-IT Interpretation |
| :--- | :--- | :--- |
| Business Context | Intent, capabilities, value streams, objectives | Product goal, OPF capability, BIAN domain, Nebras API domain, value stream, KPI |
| Information Context | Data, knowledge, semantics, vocabulary | Data contracts, canonical terms, knowledge graph, lineage, classification, glossary |
| Technology Context | Systems, services, APIs, platforms, standards | CMDB, APIs, service catalog, platform stack, deployment target, standards posture |
| Governance Context | Policies, compliance, risk, controls, ethics | CBUAE, PCI-DSS, GDPR, FAPI2, CISO controls, AI governance, HITL gates |
| Integration Context | Ecosystem, partners, interfaces, data flows | TPP/API Hub/LFI flows, mediator, outbox, downstream aggregates, partners |
| Operational Context | Processes, metrics, SLA, events, constraints | SLOs, DORA, Nebras load, incidents, runtime telemetry, capacity, support model |
| People and Org Context | Roles, culture, capabilities, policies | RACI, CAB/ARB, data owners, product owners, SRE, platform, business SMEs |

The picture's key change is that ECA **influences every ADM phase**:

- A. Initiation and Framework: define context taxonomy, ownership, and governance.
- B. Baseline Description: capture current data, system, process, control, and semantic context.
- C. Target Architecture: design target context flows, vocabularies, policies, and context products.
- D. Opportunities and Solutions: choose solutions based on fit to enterprise context, not tool fashion.
- E. Migration Planning: plan context migration, lineage, retention, and semantic transition.
- F. Implementation: enforce context contracts in pipelines, APIs, memory, RAG, and agent tools.
- G. Architecture Maintenance: monitor drift, stale context, policy changes, and operational signals.
- H. Architecture Change Management: manage context change as architecture change.

## 11.3 Research Position

ECA is best understood as a **context operating model** for Enterprise AI. Traditional Enterprise Architecture tells us what capabilities, applications, data, and technology exist. ECA tells an AI system which of those elements are relevant, trusted, authorized, current, and actionable for a given intent.

This matters because enterprise AI failure is often not caused by a lack of data. It is caused by context defects:

- Wrong source of truth.
- Stale policy.
- Ambiguous business vocabulary.
- Missing data lineage.
- Unclear owner or approval authority.
- Over-broad retrieval.
- Context that ignores runtime constraints.
- AI output not traceable to approved business intent.

ECA therefore turns context from an implicit prompt ingredient into an explicit architecture artifact. Operationally, the handoff is:

`Enterprise Sources -> Context Requirements Registry -> Context Profile -> Policy/Provenance Gate -> AgentHarness -> Context Evidence Pack`

The `AgentHarness` stays responsible for dynamic execution. ECA stays responsible for source authority, context minimization, provenance, freshness, trust scoring, policy decisions, and evidence persistence.

## 11.4 Relationship to Established Architecture and AI Sources

ECA aligns naturally with TOGAF because TOGAF treats Requirements Management as a central process across the ADM cycle. The Open Group describes TOGAF as an enterprise architecture methodology and framework, and the ADM as the method for deriving organization-specific enterprise architecture that addresses business requirements. ECA extends this by making context requirements first-class.

ECA also aligns with NIST AI RMF. NIST frames AI risk management around trustworthy AI and provides the Govern, Map, Measure, and Manage functions. ECA supports those functions by making the enterprise context of an AI use case explicit, measurable, and governable.

For semantic consistency, ECA can use W3C SKOS to model controlled vocabularies, taxonomies, synonyms, and concept schemes. That is valuable for Bank-IT because terms such as "customer", "account", "consent", "payment instruction", "TPP", "LFI", and "API Hub" need consistent meaning across humans, APIs, reports, controls, and agents.

For lineage and trust, ECA can use W3C PROV-O concepts to represent provenance across context sources, transformations, model outputs, and human approvals. That is essential when architecture decisions, regulatory evidence, or AI-generated designs must be explained later.

For security, ECA aligns with Zero Trust Architecture because access should be resource-centric and context-aware, not based on implicit network trust. In an AI system, that means context access, memory writes, tool calls, retrieval, and generated side effects all need policy evaluation.

## 11.5 ECA as the Context Layer for This Project

The current EA-Agentive-Platform architecture already has many ECA ingredients:

- Agent1 ingests requirements from Jira and Confluence.
- Agent2 assembles topology and CMDB context.
- Agent3 validates compliance context.
- Agent4 governs HITL approvals.
- Agent5 checks specification and implementation alignment.
- Agent10 defines business capability, Nebras/API Hub/LFI flows, Envoy-style gateway posture, and FINOS traceability.
- Agent6 designs OPF microservices, ACL, mediator, outbox, and Silver Copies.
- Agent7 creates DevSecOps evidence.
- Agent8 governs regulated data lifecycle, provenance, ABAC, and projections.
- Agent9 produces SLOs, runbooks, and HLD T-shirt sizing.

ECA is the discipline that turns these from separate agent outputs into a coherent context graph. The practical boundary is strict: agents may enrich context requirements and evidence, but they do not bypass the ECA pre-flight to fetch unbounded enterprise context directly into prompts.

## 11.6 Proposed ECA Architecture Model

```mermaid
flowchart LR
    ES["Enterprise Sources<br/>Jira, Confluence, CMDB, Nebras, FINOS, policy, telemetry, RACI"] --> CR["Context Requirements Registry<br/>intent, owner, classification, freshness, allowed consumers"]
    CR --> KG["Enterprise Context Graph<br/>business, data, tech, governance, integration, ops, people/org"]
    KG --> CC["Context Contract<br/>allowed use, freshness, trust, evidence"]
    CC --> CP["Context Profile<br/>task-scoped approved context pack"]
    PE["Policy Engine<br/>ABAC, DLP, HITL, regulatory controls"] --> CC
    PE --> CP
    PV["Provenance Store<br/>source lineage, transformations, approvals"] --> CP
    CP --> AH["AgentHarness<br/>dynamic tools, memory scope, model routing"]
    AH --> EP["Context Evidence Pack<br/>policy decisions, tool/model runs, artifacts, approvals, metrics"]
    EP --> PV
    EP --> KG
```

The central artifact is the **Context Profile**. Every agent task should receive a bounded context pack rather than an unbounded data dump. The canonical PlantUML rendering for this runtime boundary is maintained in `enterprise_context_architecture_v3.puml`.

## 11.7 Context Requirements Registry

ECA should introduce a `ContextRequirement` concept as the intake bridge between ordinary requirements management and governed agent execution. A context requirement is not simply a business requirement. It defines what context is needed, why it is needed, who owns it, how fresh it must be, and under which controls it may be used.

Recommended fields:

| Field | Purpose |
| :--- | :--- |
| `contextRequirementId` | Stable identifier for traceability |
| `businessIntent` | Business outcome or decision the context supports |
| `contextDomain` | Business, information, technology, governance, integration, operational, or people/org |
| `sourceSystem` | Jira, Confluence, CMDB, Nebras, FINOS, data catalog, policy store, runtime telemetry |
| `authoritativeOwner` | Business owner, data owner, system owner, CISO, SRE, platform, governance |
| `classification` | Public, internal, confidential, PII, CDE, regulated LFI, audit |
| `validityWindow` | Time period where the context is valid |
| `freshnessSlo` | Maximum tolerated age |
| `trustScore` | Confidence based on source, recency, approval, reconciliation |
| `semanticTags` | Business glossary, SKOS concept ids, BIAN domain, OPF domain |
| `provenance` | Source, transformation, agent/tool use, approval trail |
| `allowedConsumers` | Agents, tools, roles, workflows allowed to use it |
| `usagePolicy` | Retrieval, prompt injection, memory write, export, retention, masking |
| `hitlRequired` | Whether human approval is required before use or action |

`ContextRequirement` acceptance criteria:

- It is tied to a business intent, architecture artifact, control decision, or operational decision.
- It has an accountable owner and an authoritative source.
- It has classification, freshness, validity, and trust thresholds.
- It identifies allowed consumers and disallowed uses.
- It defines HITL and evidence expectations before downstream work starts.

## 11.7.1 Context Profile, Contract, and Evidence Rules

`ContextProfile` assembly rules:

- Include only context required for the task, agent authority, and decision horizon.
- Carry explicit source inclusions and exclusions.
- Inherit classification, masking, retention, and export rules from the active `ContextContract`.
- Expire when freshness SLOs, validity windows, policy state, business ownership, or operational state changes.
- Bind memory scope, tool scope, model routing, HITL gates, and evidence obligations to the workflow step.

`ContextContract` enforcement rules:

- Contracts are versioned architecture assets and must be reviewed through the same governance path as material architecture guardrails.
- Contract changes publish context-change or architecture-change events and identify dependent profiles/artifacts for revalidation.
- Contracts are enforced by policy engine, gateway, memory manager, CI/CD gates, and generated-artifact templates.
- Exceptions require explicit owner, expiry, risk acceptance, and `ContextEvidencePack` entry.

`ContextEvidencePack` rules:

- Every material HLD, LLD, DevSecOps plan, data contract, SRE review, and CAB/ARB pack cites the active profile and contract version.
- Evidence must include source links or hashes, provenance, policy decisions, approvals, retrieval summary, model/tool metadata, quality metrics, and unresolved risks.
- Evidence is immutable once attached to a decision; corrections create a new evidence pack version.
- Evidence packs are used by Agent5, CAB/ARB, CISO, Data Office, and SRE/Ops for drift detection and audit review.

## 11.8 ECA Context Domains Mapped to Agents

| ECA Domain | Primary Agents | Context Products |
| :--- | :--- | :--- |
| Business Context | Agent10, Agent1 | Capability map, value stream, Nebras/API Hub/LFI flow, BIAN mapping, Jira epic |
| Information Context | Agent8, Agent1, Agent5 | Data contracts, glossary, lineage, retention, Silver Copy, semantic tags |
| Technology Context | Agent2, Agent6, Agent7 | CMDB topology, HLD/LLD, deployment target, APIs, platform standards |
| Governance Context | Agent3, Agent4, Agent7, Agent10 | Policy mapping, compliance controls, HITL approvals, risk acceptance |
| Integration Context | Agent6, Agent2, Agent10 | ACL, mediator, outbox, partner APIs, downstream aggregates, data flows |
| Operational Context | Agent9, Agent5, Agent7 | SLOs, DORA, Nebras load, incident signals, runbooks, capacity evidence |
| People and Org Context | Agent4, Agent10, Agent1 | RACI, roles, approval groups, capability owners, data owners, SRE owners |

## 11.9 Minimal Agent Names

| Agent | Minimal Descriptive Name | Full Role | Deliverables | Outputs | Responsibilities |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Agent1 | Context Ingestor | Ingestion and Context Collector | Requirement context pack, source extraction, BIAN mapping | Structured tasks, PRD/HLD/LLD extracts, source links, initial context tags | Capture approved Jira/Confluence intent and prepare clean enterprise context for downstream agents |
| Agent2 | Topology Mapper | Infrastructure and Topology Agent | Baseline topology, CMDB map, LLD skeleton | Application dependencies, database/service map, integration topology, topology confidence notes | Translate logical requirements into current-state and target-state technology context |
| Agent3 | Compliance Gate | Regulatory Compliance Gate | Compliance decision, remediation plan, hard-stop evidence | Policy findings, rule hits, TRA trigger, masked or remediated payload guidance | Enforce CBUAE, PCI-DSS, GDPR, FAPI2, PII/CDE, and AI memory-write controls |
| Agent4 | HITL Governor | Human-in-the-Loop Governance Facilitator | Approval workflow, CAB/ARB evidence, voter validation | Approval status, rejection notes, governance audit trail, Jira sign-off updates | Coordinate human approvals for regulated, sensitive, risky, or irreversible decisions |
| Agent5 | Quality Auditor | Architecture Quality and DORA Auditor | Semantic Triangle report, quality gate, DORA telemetry | Spec/code drift findings, deployment metrics, quality score, workload amplification signals | Verify that implementation, approved design, and runtime quality remain aligned |
| Agent6 | OPF Service Architect | OPF Microservices HLD/LLD Architect | OPF HLD/LLD, ACL/Mediator design, Silver Copy plan | Ports/adapters, commands/events, outbox contract, JVM/resilience guidance, load estimate | Design governed OPF microservices that close the Agent-FTE to ACL/Mediator gap |
| Agent7 | DevSecOps Planner | FullStack Brand-Agnostic DevSecOps Engineer | DevSecOps delivery plan, security evidence model, deployment controls | SAST/SCA/SBOM/IaC/container/API gates, release evidence, CMDB destination mapping | Prepare secure, auditable, brand-agnostic delivery and deployment paths |
| Agent8 | Data Architect | Regulated LFI Data Architect | Data contract pack, lifecycle model, projection/indexing plan | Data requirements, ABAC/provenance model, retention/lineage, Silver Copy controls | Govern regulated LFI data across creation, processing, sharing, retention, archival, and deletion |
| Agent9 | Reliability Sizer | SRE Reviewer and HLD T-Shirt Sizing Agent | SRE readiness review, HLD T-shirt size, runbook/backlog | SLOs, JVM tuning, burn-rate policy, RCA workflow, Jira reliability add-ons | Validate operability, capacity, resilience, and next-release reliability work |
| Agent10 | Business Mapper | OPF Business Architect | Business capability map, Nebras/API Hub/LFI alignment, FINOS traceability | Value stream, stakeholder map, gateway policy posture, HLD inputs for Agents 6-9 | Anchor AI and architecture work in business intent, regulatory context, and enterprise capability ownership |

## 11.10 ECA Research Findings for Enterprise AI

### Finding 1: Context is the enterprise control plane for AI

Enterprise AI cannot safely infer the enterprise operating model from documents alone. It needs a controlled context plane that defines source authority, semantics, policy, lineage, operational state, and approval boundaries.

### Finding 2: Requirements Management becomes Context Requirements Management

The attachment correctly places Requirements Management at the center. For Enterprise AI, requirements should capture not only what the system must do, but also what context the AI is allowed to use to decide, design, summarize, generate, deploy, or recommend.

### Finding 3: Semantic consistency is a risk control

In banking, inconsistent vocabulary becomes regulatory and operational risk. "Account", "customer", "consent", "transaction", "counterparty", "payment", "consumer", and "legal entity" can differ across systems. ECA should enforce controlled vocabulary and semantic mapping before AI-generated outputs become architecture artifacts.

### Finding 4: Provenance is mandatory for AI-generated architecture

AI decisions must be traceable to source context, policy, model/tool run, human approval, and downstream artifact. Without provenance, an AI-generated architecture is hard to audit, defend, or safely change.

### Finding 5: ECA reduces AI sprawl

Many enterprise AI programs create scattered copilots, RAG indexes, agents, and dashboards. ECA reduces sprawl by creating shared context products, context contracts, reusable vocabularies, and governance gates.

### Finding 6: Operational context must influence AI output

Enterprise AI designs often ignore runtime facts. In this project, Nebras load, DORA metrics, SLOs, incident state, Silver Copy lag, and platform capacity should influence design recommendations and HLD T-shirt sizing.

## 11.11 Bank-IT Implementation Strategy

### Phase 1: Define the Context Taxonomy

Create a controlled context taxonomy with seven domains from the attachment. Link every context item to owner, source, classification, freshness, retention, trust score, and allowed consumers.

### Phase 2: Build the Context Requirements Registry

Extend the existing requirements flow so Agent1 and Agent10 can emit context requirements. Store them as architecture artifacts and attach them to Jira epics and Confluence HLD/LLD pages.

### Phase 3: Establish the Enterprise Context Graph

Use a hybrid context store:

- PostgreSQL for context metadata and approvals.
- pgvector or Qdrant for semantic retrieval.
- SKOS-style vocabulary for concepts, synonyms, and taxonomy.
- PROV-O-style lineage for provenance and source traceability.
- Redis semantic cache for repeated, approved, safe context packs.

### Phase 4: Add Context Profiles Before Agent Harness Execution

Before invoking an agent, ECA should assemble an approved Context Profile and pass only the approved profile reference and content summary to the harness:

- Business intent.
- Relevant capability and value stream.
- Allowed source documents.
- Data classifications.
- Policy controls.
- Approved tools and APIs.
- Memory read/write scope.
- HITL requirements.
- Expiry and freshness constraints.

### Phase 5: Enforce Context Contracts

Every HLD, LLD, DevSecOps plan, data contract, and SRE review should cite the context profile used to produce it. If the profile changes, the derived artifact becomes stale and should be revalidated. The harness should emit a Context Evidence Pack after each task so ECA can bind generated artifacts to provenance, policy decisions, HITL approvals, tool/model runs, and quality metrics.

### Phase 6: Measure Context Quality

Add context metrics:

| Metric | Why It Matters |
| :--- | :--- |
| Context precision | Measures whether retrieved context was relevant |
| Context freshness | Prevents stale policies, APIs, and topology |
| Provenance coverage | Shows how much context is traceable to source |
| Vocabulary conflict rate | Finds semantic inconsistency across domains |
| Context trust score | Helps route between automation, HITL, or hard-stop |
| Context injection latency | Tracks TTFT and workflow delay caused by context loading |
| Token overhead | Measures how much context cost is added per task |
| HITL override rate | Detects where AI context was insufficient or wrong |
| Decision reversal rate | Tracks architecture decisions later invalidated by missing context |

## 11.12 ECA Tech Stack Recommendation

| Layer | Recommended Stack | Purpose |
| :--- | :--- | :--- |
| Context ingestion | Managed harness runtime, Confluence/Jira/CMDB/Nebras clients | Pull and normalize enterprise context |
| Durable workflow | Temporal | Pause and resume context validation, HITL approvals, and revalidation |
| Event backbone | Kafka/MSK | Publish context-change, policy-change, topology-change, and architecture-change events |
| Metadata store | PostgreSQL | Store context requirements, approvals, classifications, contracts, and lineage pointers |
| Semantic retrieval | pgvector or Qdrant | Retrieve relevant approved context by meaning |
| Knowledge model | SKOS-style vocabulary, RDF/OWL option, graph store option | Normalize concepts, synonyms, and domain relationships |
| Provenance model | PROV-O-style provenance | Record source, generation, transformation, agent/tool use, and approval |
| Cache | Redis semantic cache | Reduce repeated context assembly and TTFT |
| Policy enforcement | OPA or equivalent, ABAC, DLP, gateway policy | Decide whether context can be used, shown, stored, or acted on |
| Gateway | Kong Agent Gateway, mTLS/DPoP/FAPI2 | Inspect prompts, tool calls, data movement, and outbound actions |
| Observability | OpenTelemetry, SLO dashboards, DORA, context quality metrics | Monitor context quality, agent decisions, model routing, and operational impact |

## 11.13 ECA Deliverables

| Deliverable | Description |
| :--- | :--- |
| ECA Context Taxonomy | Seven-domain classification model from the attachment |
| Context Requirements Registry | Repository of required context per initiative, agent, decision, and architecture artifact |
| Context Contract | Machine-readable contract defining allowed context sources, owners, controls, freshness, and usage |
| Enterprise Context Graph | Linked representation of business, information, technology, governance, integration, operational, and people/org context |
| Context Profile | Task-specific context pack used by an agent invocation |
| Context Evidence Pack | Provenance, approvals, source links, metrics, and policy decisions for generated artifacts |
| Context Quality Dashboard | Metrics for freshness, precision, provenance, semantic conflicts, and HITL overrides |

## 11.14 Application to OPF Automation Line

For the OPF automation line, ECA should become a decoupled pre-flight and continuous evidence loop across Agent1-Agent10 execution:

1. ECA normalizes enterprise sources into context requirements, classifications, source authority, freshness SLOs, semantic tags, policy obligations, and provenance references.
2. Agent1 and Agent2 enrich the registry with approved requirement, BIAN, topology, and CMDB confidence context.
3. Agent10 contributes business capability, Nebras domain, API Hub/LFI/TPP flow, FINOS vocabulary, and gateway posture.
4. Agent3 contributes governance and compliance controls, including CBUAE, PCI-DSS, GDPR, FAPI2, DLP, memory-write, and hard-stop rules.
5. Agent8 contributes information context: data contracts, classification, provenance, ABAC, retention, consent, and Silver Copy rules.
6. Agent4 approves context use where sensitive, regulated, or irreversible decisions are involved.
7. ECA issues the approved Context Profile to the `AgentHarness`.
8. Agent6 consumes the approved Context Profile to generate HLD/LLD and ACL/Mediator design.
9. Agent7, Agent8, and Agent9 add DevSecOps, data, and operational readiness outputs.
10. ECA records the Context Evidence Pack with source provenance, approvals, policy decisions, tool/model runs, generated artifact hashes, quality metrics, and revalidation triggers.

This shifts the architecture from "agent generates design from documents" to "agent generates design from governed enterprise context."

## 11.15 Risks and Controls

| Risk | Control |
| :--- | :--- |
| Over-retrieval leaks sensitive data into prompts | Context minimization, DLP, ABAC, data classification, masking |
| Stale context drives wrong architecture | Freshness SLOs, validity windows, context-change events |
| Conflicting vocabulary creates wrong mappings | SKOS-style controlled vocabulary, glossary owner, semantic conflict review |
| AI uses unapproved source | Source allow-list, provenance validation, context contract enforcement |
| Context pack becomes too large and expensive | Context ranking, summarization, semantic cache, model cascade routing |
| Prompt injection enters memory | Ingestion screening, memory write filter, trust score, quarantine |
| Generated artifact lacks auditability | PROV-O-style lineage, evidence pack, approval trail |
| Autonomous action bypasses governance | HITL gate, policy engine, gateway inspection, deterministic hard-stop |

## 11.16 Recommended Next Architecture Changes

1. Establish ECA as a separate context service boundary, not as an Agent11 persona.
2. Add `ContextRequirement`, `ContextProfile`, and `ContextEvidencePack` records to the architecture contract.
3. Add `context-architecture-events` Kafka topic.
4. Keep Agent1, Agent2, Agent3, Agent4, Agent5, Agent8, Agent9, and Agent10 as context contributors and evidence consumers, not owners of the full ECA boundary.
5. Extend memory and evidence contracts with context classification, trust score, TTL, source provenance, and profile id.
6. Add context policy checks before tool calls and context evidence capture after tool calls.
7. Add context evidence to all generated HLD/LLD, DevSecOps, data, and SRE outputs.
8. Add context quality metrics to Agent5 and SRE dashboards.

## 11.17 Sources

- Attached image: `Enterprise Context Architecture.jpeg`, supplied in this chat session.
- The Open Group TOGAF Standard: https://www.opengroup.org/togaf
- The Open Group TOGAF Standard, 10th Edition downloads: https://www.opengroup.org/togaf-standard-10th-edition-downloads
- NIST AI Risk Management Framework: https://www.nist.gov/itl/ai-risk-management-framework
- NIST AI RMF Playbook: https://airc.nist.gov/airmf-resources/playbook/
- W3C SKOS Primer: https://www.w3.org/TR/skos-primer/
- W3C PROV-O: https://www.w3.org/TR/prov-o/
- BIAN Service Landscape: https://bian.org/deliverables/service-landscape/
- Nebras UAE Open Finance API Specifications: https://github.com/ozoneapi/nebras-api-specs
- NIST SP 800-207 Zero Trust Architecture: https://csrc.nist.gov/pubs/sp/800/207/final
