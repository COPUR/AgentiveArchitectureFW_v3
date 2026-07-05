# Strategy, Governance, and Roadmaps - EA-Agentive-Platform v3

The strategy and governance domain defines how EA-Agentive-Platform v3 is funded, controlled, improved, and audited. It links the roadmap, ADRs, Tech Radar, technical debt, Agent-FTE employment, skill promotion, and evidence reuse into one operating model.

## 0. Enterprise Context Architecture Strategic Doctrine

**ECA Vision**: every EA-Agentive-Platform AI, agent, and architecture decision is grounded in governed enterprise context, so agent work remains explainable, auditable, regulator-ready, and aligned to business intent.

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
*   **Implementation Code**: `x_bank-core/2_strategic_decisions_v3.md` & `src/main/java/com/xbank/harness/prompts/Templates.java`
*   **Implementation Status**: ADRs are documented in Markdown and partially reflected in prompt templates. A formal ADR registry parser remains planned.
*   **Mechanism**:
    *   `2_strategic_decisions_v3.md` documents our active approved ADRs:
        *   **ADR-001**: Localized AI Orchestration for Data Sovereignty.
        *   **ADR-002**: Event-Driven Transaction Temporal Pattern.
        *   **ADR-003**: OAuth 2.1 & FAPI2 Compliance.
        *   **ADR-004**: Zero-Trust Log Sanitization.
    *   `Templates.java` embeds baseline ADR boundaries into system prompting parameters. Full automatic compliance is enforced only where deterministic gates exist; broader policy-as-code coverage remains planned.

## 2. Zero Trust Incident Response (Kill Switch)
*   **Mechanism**: If any agent behaves anomalously or breaches authorization, the CISO can trigger a hardware-level Kill Switch, instantly revoking the SPIFFE ID and freezing memory writes to ensure strict boundary enforcement.

## 3. EA-Agentive-Platform Enterprise Tech Radar
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/Agent5Dora.java`
*   **Implementation Status**: Legacy scaffold exists; v3 tech-radar generation remains planned.
*   **Mechanism**: Agent 5 monitors development repositories and physical environments. Any newly detected technologies or libraries are evaluated and logged as "Assess", "Hold", "Trial", or "Adopt" entries inside our central portfolio, maintaining standard TOGAF Architecture Change Management.

## 4. Technical Debt Index & Strategic Decision Helper
*   **Implementation Code**: `src/main/java/com/xbank/harness/observability/DebtCalculator.java`
*   **Implementation Status**: Placeholder exists; executable TDI rules remain planned.
*   **Mechanism**:
    *   `DebtCalculator.java` programmatically scans codebase complexity, coupling, and unmasked logging leaks. It computes a Technical Debt Index (TDI) to automatically generate refactoring backlogs in Jira.
    *   Our weighted alternative-assessment matrices (evaluating factors like sovereignty compliance, TCO, and API customization) are implemented inside our automated decision-maker helper, recommending optimal paths.

## 5. Software AG Alfabet & CMDB CDC Integration
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/AlfabetClient.java`; CMDB CDC listener remains planned.
*   **Mechanism**:
    *   `AlfabetClient.java` represents the tool boundary for querying or updating central portfolio/topology evidence.
    *   A future `CmdbCdcListener` should run as a continuous background listener, consuming Change Data Capture (CDC) events from CMDB over the `cmdb-cdc-updates` Kafka topic. Any physical drift should trigger a Semantic Triangle reconciliation.

## 6. Chapter Developer Performance & Psychological Safety
*   **Implementation Code**: `src/main/java/com/xbank/harness/observability/TokenTracker.java` & `src/main/java/com/xbank/harness/agents/Agent5Dora.java`
*   **Mechanism**: To prevent developer burnout and protect psychological safety, all developer-level VCS metrics are fully anonymized at the chapter/tribe layer. Summaries focus exclusively on macro bottlenecks (such as CI/CD runner wait times) to drive systematic infrastructure improvements.

## 7. Open Finance Center of Excellence Pattern Skillset
*   **Implementation Code**: `src/main/java/com/xbank/harness/architecture/skillset/OpfArchitectureSkillset.java`
*   **Mechanism**:
    *   The Center of Excellence maintains a reusable skillset for Open Finance/OPF business architecture, microservice design patterns, ACL/Mediator integration, DevSecOps gates, regulated data lifecycle, SRE release reviews, and HLD T-shirt sizing.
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

## 10. Agent-FTE Employment Strategy

The strategic operating model is to employ agents as governed digital FTEs under human accountability. Agent-FTEs are assigned to architecture work only when a named business intent, ECA Context Profile, RACI owner, budget policy, skill pack, and evidence obligation are present.

![Agent-FTE Operating Model](x_bank-core/agent_fte_operating_model_v3.svg)

| Strategic Question | CEC-Level Answer |
| :--- | :--- |
| What is being employed? | A bounded Agent-FTE role: model-agnostic reasoning plus managed harness controls, approved tools, memory scope, skill pack, and stop condition. |
| Who is accountable? | The human RACI owner remains accountable for acceptance, risk, exception approval, production side effects, and funding. |
| How is work assigned? | Jira work is classified as project, initiative, epic, story, task, bug, spike, risk, tech debt, change, or incident before agent routing. |
| How is work controlled? | ECA context gate, skill gate, economy gate, HITL gate, deterministic fallback, W3C trace, epoch time, and evidence pack. |
| How is value measured? | Cost per accepted ADR/HLD/LLD/evidence pack, cycle-time compression, risk avoided, evidence reuse, and accepted output quality. |

## 11. Agent Economy and ROI Governance

The platform should not justify AI by token volume. The executive case is that agentic delivery turns architecture work into measurable governed outcomes while controlling inference spend before it is incurred.

![Agent Economy and ROI Diagram](x_bank-core/agent_economics_roi_v3.svg)

| ROI Lever | Measurement | Governance Use |
| :--- | :--- | :--- |
| Cycle-time compression | Lead time from Jira intake to accepted ADR/HLD/LLD/evidence pack. | Shows whether Agent-FTEs remove architecture queue time without lowering quality. |
| Risk avoided | Pre-build compliance/security/data/SRE findings caught before implementation. | Converts risk controls into measurable avoided rework and avoided incident exposure. |
| Evidence reuse | Percentage of context/evidence reused from prior approved packs. | Reduces token demand and improves audit consistency. |
| Quality yield | Accepted architecture decisions per model/tool spend. | Prevents the platform from optimizing only for cheap tokens. |
| Budget discipline | Budget blocks, cost exceptions, and spend by agent/work item/model profile. | Supports showback, chargeback, entitlement, and roadmap funding decisions. |

Budget policy is enforced in the harness path through deterministic context compilation, token/cost estimation, model-profile routing, and `AiEconomyLedger` records. A future prompt optimizer can be advisory, but it must remain horizontally scalable, bypassable, and subordinate to policy.

## 12. Agent Skill Improvement Governance

Agent skills improve through governed skill packs, not unreviewed prompt edits. A skill pack can include prompt changes, tool schemas, model-routing policy, evaluation data, pattern-library updates, and acceptance thresholds.

![Agent Skill Gates](x_bank-core/agent_skill_gates_v3.svg)

| Gate | Decision Rule |
| :--- | :--- |
| Offline evaluation | No skill pack is promoted unless it improves or preserves benchmarked quality against prior Jira work. |
| Threat and policy review | Prompt-injection, data leakage, PII/CDE, memory-write, source-provenance, and policy impacts are reviewed before activation. |
| Economy review | Skill changes must show expected cost, latency, context-window, and quality-yield impact. |
| Agent4/CAB approval | Material changes to production guardrails, Jira mutation behavior, evidence policy, or model routing require HITL approval. |
| Canary and rollback | New skills start on bounded Jira epics and retain a rollback pointer to the prior approved skill pack. |
