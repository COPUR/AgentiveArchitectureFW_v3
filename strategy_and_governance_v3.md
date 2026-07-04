# Strategy, Governance & Roadmaps - X_Bank V3 Directory Mapping

The Strategy & Governance domain governs our strategic roadmap, Architectural Decision Records (ADRs), Tech Radar, Technical Debt Index (TDI) calculations, and enterprise integrations. It maps directly to our directory structure:

## 0. Enterprise Context Architecture Strategic Doctrine

**ECA Vision**: every X_Bank AI, agent, and architecture decision is grounded in the right governed enterprise context, so autonomy remains explainable, auditable, regulator-ready, and aligned to business intent.

**ECA Mission**: build and govern the enterprise context layer that turns approved business, information, technology, governance, integration, operational, and people/org signals into minimal, trusted, policy-enforced context for Agent1-Agent10 and TOGAF ADM decisions.

ECA is a strategic architecture discipline, not a new document repository. It makes context a governed architecture asset with explicit ownership, classification, freshness, provenance, allowed use, evidence, and change control. Part 11, [Enterprise Context Architecture Research](x_bank-core/11_enterprise_context_architecture_research_v3.md), is the canonical reference for ECA definitions and operating rules.

### ECA Principles

- **Intent first**: context is assembled to answer a named business intent, architecture decision, risk question, or operational decision.
- **Minimum necessary context**: agents receive a bounded `ContextProfile`, not an unrestricted data dump.
- **Authoritative source over convenience**: source ownership, lineage, approval state, and freshness decide whether context can be used.
- **Semantic consistency**: business vocabulary, BIAN/OPF domains, Nebras/API Hub terms, data contracts, and FINOS vocabulary must be reconciled before downstream design.
- **Policy at every boundary**: retrieval, prompt injection, tool calls, memory reads/writes, exports, and generated actions are policy-evaluated.
- **Evidence by default**: architecture outputs carry a `ContextEvidencePack` that records sources, policy decisions, approvals, model/tool runs, and exceptions.
- **Change triggers revalidation**: when a `ContextContract` or `ContextProfile` changes, derived HLDs, LLDs, control evidence, and SRE reviews become candidates for revalidation.

### ECA Governance Decision Rules

- No governed agent task proceeds without a traceable `ContextRequirement` tied to business intent and owner.
- No context is used for design, compliance, deployment, or external action unless it has source authority, classification, freshness, trust score, and provenance.
- Confidential, PII, CDE, regulated LFI, or audit context requires masking, ABAC/DLP policy checks, and HITL approval where the usage policy requires it.
- Conflicting sources are resolved by authoritative ownership; unresolved material conflicts pause the workflow for Agent4/CAB/ARB or data-owner decision.
- Low-trust context may support discovery only; it must not drive final recommendations, automated code generation, deployment gates, or regulator-facing evidence.
- Memory writes are blocked unless the context is sanitized, classified, trust-scored, provenance-linked, and allowed by the active `ContextContract`.
- Autonomous side effects require an approved `ContextProfile`, attached `ContextEvidencePack`, gateway policy approval, and a deterministic stop or kill-switch path.

## 1. Strategic Architectural Decision Records (ADRs)
*   **Implementation Code**: `docs/architecture_codex.md` & `app/prompts/Templates.java`
*   **Mechanism**:
    *   `docs/architecture_codex.md` documents our active approved ADRs:
        *   **ADR-001**: Localized AI Orchestration for Data Sovereignty.
        *   **ADR-002**: Event-Driven Transaction Temporal Pattern.
        *   **ADR-003**: OAuth 2.1 & FAPI2 Compliance.
        *   **ADR-004**: Zero-Trust Log Sanitization.
    *   `app/prompts/Templates.java` embeds these ADR boundaries directly into the system prompting parameters of our five agents, ensuring that all generated low-level code or designs automatically comply with our strategic decisions and regulations (e.g., CBUAE Cloud Computing Regulation, PCI-DSS v4, GDPR Article 32).

## 2. Zero Trust Incident Response (Kill Switch)
*   **Mechanism**: If any agent behaves anomalously or breaches authorization, the CISO can trigger a hardware-level Kill Switch, instantly revoking the SPIFFE ID and freezing memory writes to ensure strict boundary enforcement.

## 3. X_Bank Enterprise Tech Radar
*   **Implementation Code**: `app/agents/Agent5Dora.java`
*   **Mechanism**: Agent 5 monitors development repositories and physical environments. Any newly detected technologies or libraries are evaluated and logged as "Assess", "Hold", "Trial", or "Adopt" entries inside our central portfolio, maintaining standard TOGAF Architecture Change Management.

## 4. Technical Debt Index & Strategic Decision Helper
*   **Implementation Code**: `app/observability/DebtCalculator.java`
*   **Mechanism**:
    *   `DebtCalculator.java` programmatically scans codebase complexity, coupling, and unmasked logging leaks. It computes a Technical Debt Index (TDI) to automatically generate refactoring backlogs in Jira.
    *   Our weighted alternative-assessment matrices (evaluating factors like sovereignty compliance, TCO, and API customization) are implemented inside our automated decision-maker helper, recommending optimal paths.

## 5. Software AG Alfabet & CMDB CDC Integration
*   **Implementation Code**: `app/agents/tools/AlfabetClient.java` & `scripts/CmdbCdcListener.java`
*   **Mechanism**:
    *   `app/agents/tools/AlfabetClient.java` automates REST POST updates to our central portfolio, keeping our Software AG Alfabet logical architectural model synchronized with actual deployments.
    *   `CmdbCdcListener.java` runs as a continuous background listener on EKS, consuming Change Data Capture (CDC) events from our CMDB over the `cmdb-cdc-updates` Kafka topic. Any physical drift instantly triggers a Semantic Triangle reconciliation.

## 6. Chapter Developer Performance & Psychological Safety
*   **Implementation Code**: `app/observability/TokenTracker.java` & `app/agents/Agent5Dora.java`
*   **Mechanism**: To prevent developer burnout and protect psychological safety, all developer-level VCS metrics are fully anonymized at the chapter/tribe layer. Summaries focus exclusively on macro bottlenecks (such as CI/CD runner wait times) to drive systematic infrastructure improvements.

## 7. OPF Center of Excellence Pattern Skillset
*   **Implementation Code**: `src/main/java/com/xbank/harness/architecture/skillset/OpfArchitectureSkillset.java`
*   **Mechanism**:
    *   The Center of Excellence maintains a reusable skillset for OPF business architecture, microservice design patterns, ACL/Mediator integration, DevSecOps gates, regulated data lifecycle, SRE release reviews, and HLD T-shirt sizing.
    *   Agent6-Agent10 use this skillset to keep architecture decisions consistent across UAECB-regulated OPF domains.
    *   The skillset is source-calibrated from Java design patterns, FTGO, PiggyMetrics, microservices design-pattern references, DevSecOps references, open-finance references, OBP API, FINOS, Envoy, Nebras API specs, and SRE-agent/SRE reference repositories.
    *   Pattern updates are treated as governed architecture assets and must be reviewed through CAB/ARB when they change production guardrails.

## 8. Agent10 Business Architecture Governance
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/Agent10BusinessArchitect.java`
*   **Mechanism**:
    *   Agent10 records business capability ownership, Nebras version/errata alignment, TPP/API Hub/LFI responsibilities, gateway policy posture, and FINOS control traceability in the HLD.
    *   Its outputs seed Jira epics and Front Deployed Engineer approval gates before Agent6 emits technical LLD artifacts.
    *   Gateway policy and FINOS control mappings are treated as governed architecture decisions, not local implementation preferences.

## 9. Enterprise Context Architecture Governance
*   **Canonical Definitions**: `ContextRequirement`, `ContextProfile`, `ContextContract`, `ContextEvidencePack`, and `EnterpriseContextGraph` are defined in [Part 11](x_bank-core/11_enterprise_context_architecture_research_v3.md#1112-canonical-eca-definitions).
*   **Governance Model**:
    *   Enterprise Architecture owns the ECA taxonomy, context decision rules, and alignment to TOGAF ADM.
    *   Business/Product owns business intent, capability mapping, value streams, KPI context, and acceptance of business-context requirements.
    *   Data Office owns information context, glossary terms, lineage, data contracts, classification, retention, and regulated LFI data rules.
    *   Security/Compliance owns governance context, policy controls, AI risk, DLP, CDE/PII restrictions, and compliance evidence acceptance.
    *   SRE/Ops owns operational context, SLOs, incidents, capacity, burn-rate signals, and reliability revalidation triggers.
    *   CAB/ARB approves material changes to context contracts, trust thresholds, external side effects, and policy exceptions.
*   **Strategic Gates**:
    *   Backlog intake requires an initial `ContextRequirement` set.
    *   HLD/LLD generation requires an approved `ContextProfile`.
    *   CAB/ARB review requires a `ContextEvidencePack`.
    *   Production release requires active `ContextContract` compliance and no stale mandatory context.
