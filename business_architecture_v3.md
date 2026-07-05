# Business Architecture and Scrum Execution - EA-Agentive-Platform v3

Business architecture is the entry point for governed agent work. It makes business intent, capability ownership, value-stream impact, Open Finance domain meaning, and stakeholder authority explicit before the managed harness executes architecture tasks.

## 0. Enterprise Context Architecture Business Mission

Business Architecture is the front door for Enterprise Context Architecture (ECA). Its mission is to prove why the work matters, who owns the decision, which context is allowed, and which evidence is required.

The ECA business vision is that every AI-generated architecture output can answer five business questions:

- What business intent, capability, value stream, and KPI is this serving?
- Which Open Finance/OPF, BIAN, Nebras/API Hub, LFI, TPP, and FINOS vocabulary applies?
- Who owns the decision, data, process, risk, and acceptance?
- Which context was approved for the agent to use, and which context was excluded?
- What evidence proves the output is still aligned to the current enterprise context?

Business Architecture therefore owns the business side of the canonical ECA artifacts defined in [Part 11: Enterprise Context Architecture Research](x_bank-core/11_enterprise_context_architecture_research_v3.md):

| Canonical ECA Artifact | Business Architecture Accountability |
| :--- | :--- |
| `ContextRequirement` | Define business intent, capability, value stream, KPI, stakeholder, and decision need before work enters HLD/LLD flow. |
| `ContextProfile` | Confirm that the bounded context pack includes the correct business, partner, regulatory, and ownership context for the task. |
| `ContextContract` | Accept business ownership, allowed usage, freshness, escalation, and revalidation expectations for business context. |
| `ContextEvidencePack` | Review the sources, approvals, exceptions, and traceability that justify generated business and architecture outputs. |
| `EnterpriseContextGraph` | Keep capability, value-stream, RACI, Nebras/API Hub, FINOS, and BIAN relationships connected to data, technology, governance, and operations. |

### Business Decision Rules

- A Jira epic or architecture initiative is not ECA-ready until it has a named business intent, accountable owner, capability, value stream, and initial `ContextRequirement` set.
- Agent10 must resolve business vocabulary conflicts before Agent6 turns the work into bounded contexts, ACLs, mediator contracts, or Silver Copy obligations.
- Context that lacks an accountable business owner can be used for discovery only, not for final HLD/LLD recommendations or CAB evidence.
- Any material change to Nebras/API Hub obligations, LFI responsibility, consent flow, KPI target, or stakeholder authority invalidates the affected `ContextProfile` and triggers revalidation.
- Human approval is mandatory when the agent output changes customer-facing obligations, regulated data use, partner/API Hub responsibilities, risk acceptance, or production decision authority.

## 1. Requirements Ingestion & Mapping (The Scrum Backlog)
*   **Confluence Space Templates & PRDs**: Current tool boundary is `src/main/java/com/xbank/harness/agents/tools/ConfluenceConnector.java`; a dedicated ingestion adapter remains planned.
*   **Blueprint Creator App Metadata**: Read by `src/main/java/com/xbank/harness/ingestion/application/service/IngestionService.java`.
*   **Comala Workflows Approvals**: Target integration for governance webhooks; durable implementation remains planned.
*   **Jira Backlog Generation**: Current tool boundary is `src/main/java/com/xbank/harness/agents/tools/JiraConnector.java`; a dedicated backlog adapter remains planned.
*   **BIAN Domain Alignment**: Executed by `src/main/java/com/xbank/harness/ingestion/application/service/IngestionService.java`. Target success metric is 100% agreement when checked against standard BIAN service domains.

## 2. Scrum Ceremonies in the SDLC & ADM Cycle
*   **Sprint Planning (ADM Phase A/B/C/D)**:
    *   **Mechanism**: The Ingestion Domain checks for previous capability reuse before sprint commitments. Enterprise Architects oversee this to ensure third-party engineering avoids building redundant, tightly-coupled services.
*   **Daily Standup (ADM Phase G - Governance)**:
    *   **Mechanism**: Agent 3 scans active developer commits in the CI/CD pipeline. Any unauthenticated route to the CDE triggers a hard-stop, instantly notifying developers and satisfying PCI-DSS v4 req 1.2 for Security & Compliance Officers (CISO).
*   **Sprint Review & Demo (ADM Phase E/F - Solutions & Migration)**:
    *   **Mechanism**: Agent 5 evaluates whether the physical running code aligns perfectly with our Confluence specifications (Semantic Triangle Check).
*   **Stakeholder Sign-Off Facilitation (Agent 4)**:
    *   **Mechanism**: Agent 4 maps OIDC RBAC roles via the Enterprise IdP and pauses the Temporal workflow. It orchestrates voting and generates Google Slides for mandatory CAB, CISO, and SRE approvals.
*   **Sprint Retrospective (ADM Phase H - Change Management)**:
    *   **Mechanism**: The Quality Domain (Agent 5) computes anonymized DORA metrics and engineering bottlenecks (wait times) to protect developer psychological safety while measuring velocity.

## 3. Agent10 Open Finance Business Architecture
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/Agent10BusinessArchitect.java`
*   **Mechanism**:
    *   Agent10 turns an Open Finance/OPF initiative into a business capability, value stream, stakeholder map, and TPP/API Hub/LFI responsibility model before Agent6 creates the microservice LLD.
    *   It aligns Nebras Standards APIs, Ozone Connect APIs, API Hub obligations, version/errata posture, consent traceability, and LFI data ownership.
    *   It defines Envoy-style gateway policy expectations for versioned routes, external authorization, rate limits, retries, canaries, rollback, and route-level observability.
    *   It maps FINOS-aligned business artifacts into the HLD: FDC3 contexts/intents, Common Domain Model vocabulary, Waltz portfolio metadata, Common Cloud Controls evidence, CALM architecture-as-code, TRAC D.A.P. governed-model workflow, and AI governance risks.
    *   Its handoff provides Agent6 bounded-context and ACL vocabulary, Agent7 control evidence, Agent8 data-contract obligations, and Agent9 HLD T-shirt sizing drivers.
