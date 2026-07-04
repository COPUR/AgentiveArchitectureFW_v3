# Part 12: ECA Acceptance Criteria and Rollout Verification

## 12.1 Acceptance Scope

Enterprise Context Architecture adoption is accepted only when every production-bound Agent1-Agent10 action is preceded by a governed context pre-flight and followed by attached evidence. This artifact defines the end-to-end acceptance bar for that adoption without prescribing the implementation owned by the context-domain or harness-integration workstreams.

The acceptance target is the chain:

`ContextRequirement -> ContextContract -> ContextProfile -> Policy Decision -> AgentHarness Invocation -> ContextEvidencePack`

The tests in this repository keep the acceptance contract visible while the runtime implementation is still landing.

## 12.2 End-to-End Acceptance Criteria

| ID | Scenario | Acceptance Criteria | Verification Signal | Trace |
| :--- | :--- | :--- | :--- | :--- |
| ECA-E2E-001 | Context assembly | Given a named business intent and approved `ContextRequirement` inputs, the ECA layer assembles one bounded `ContextProfile` containing only minimum necessary context, allowed sources, owners, classifications, freshness metadata, trust scores, provenance links, allowed consumers, allowed tools, and memory scope. The profile must exclude unapproved sources and record why each mandatory context item was included, excluded, or missing. | Automated test proves a profile can be assembled from mixed business, information, governance, technology, integration, operational, and people/org requirements, and that over-broad context is absent from the profile. | REQ-ARCH-01, REQ-ARCH-04, REQ-MEM-02 |
| ECA-E2E-002 | Policy denial | Given missing authority, insufficient trust score, disallowed classification, failed ABAC/DLP, prompt-injection risk, or source-policy mismatch, the ECA layer denies the context before prompt assembly, tool execution, memory write, Kafka publication, or external side effect. The denial must be fail-closed and auditable. | Automated test proves the denied request does not reach `AgentHarness`, does not invoke tools, does not persist memory, and emits a denial decision with policy id, reason, actor, source, and correlation id. | REQ-ARCH-03, REQ-MEM-01, REQ-SEC-01 |
| ECA-E2E-003 | Expired context | Given a mandatory context item whose `validityWindow` or `freshnessSlo` has expired, the ECA layer marks the `ContextProfile` invalid, prevents final architecture recommendations and deployment gates, and opens revalidation rather than silently using stale data. | Automated test proves expired mandatory context pauses or rejects the workflow, marks derived artifacts stale, and records the stale source, expiry timestamp, owning role, and revalidation action. | REQ-ARCH-02, REQ-RUN-01, REQ-SEC-01 |
| ECA-E2E-004 | HITL-required context | Given confidential, PII, CDE, regulated LFI, audit, irreversible deployment, traffic isolation, rollback, data repair, partner notification, or regulator-facing context, the ECA layer requires Agent4/CAB/ARB approval before agent use or side effect. Approval must be durable across workflow pauses. Rejection, timeout, or missing quorum must deny. | Automated test proves HITL-required context creates a durable pending approval, blocks harness execution until approval, attaches approver identity and decision evidence on approval, and fails closed on rejection or timeout. | REQ-ARCH-02, REQ-RUN-01, REQ-SEC-01 |
| ECA-E2E-005 | Evidence pack attachment | Given any generated HLD, LLD, DevSecOps plan, data contract, SRE review, CAB pack, or release gate produced with ECA context, the output includes a `ContextEvidencePack` reference or embedded section. The evidence pack must include context profile id/version, context requirement ids, source provenance, policy decisions, HITL approvals, model/tool run metadata, quality metrics, exceptions, and correlation id. | Automated test proves a generated artifact cannot be marked complete unless evidence is attached and contains the mandatory fields needed for audit and revalidation. | REQ-ARCH-03, REQ-ARCH-04, REQ-MEM-02 |

## 12.3 Non-Negotiable Release Gates

| Gate | Pass Criteria | Fail Criteria |
| :--- | :--- | :--- |
| Backlog intake | Every governed agent task has at least one `ContextRequirement` tied to business intent, owner, source, classification, trust score, and freshness expectation. | Task enters automated design or implementation without traceable context requirements. |
| Context profile approval | `ContextProfile` is approved, minimal, policy-checked, and scoped to a specific agent invocation or human decision. | Context is injected as raw document retrieval, broad memory recall, or unchecked prompt text. |
| Policy enforcement | Retrieval, prompt assembly, tool calls, memory reads/writes, evidence export, and side effects all pass policy checks or fail closed. | Any boundary relies on model judgment alone, missing policy metadata, or implicit trust from identity. |
| HITL durability | Required human approval pauses are durable and survive worker restart, long approval windows, and retry. | Approval state is held only in process memory or missing quorum still allows execution. |
| Evidence completeness | Material outputs have a `ContextEvidencePack` with the mandatory fields in ECA-E2E-005. | Architecture, deployment, or governance artifact is complete without evidence. |
| Revalidation | Expired, changed, revoked, or policy-incompatible context invalidates affected profiles and derived artifacts. | Stale profile continues to drive final recommendations or release gates. |

## 12.4 Rollout Verification Checklist

| Phase | Purpose | Entry Checks | Exit Checks | Rollback / Hold Trigger |
| :--- | :--- | :--- | :--- | :--- |
| R0 - Acceptance baseline | Lock the acceptance contract before runtime implementation. | Part 11 ECA research exists; this Part 12 artifact is versioned; JUnit acceptance-contract tests pass. | Scenario IDs ECA-E2E-001 through ECA-E2E-005 are present in docs and test scaffolding. | Missing scenario coverage or unreviewed acceptance criteria. |
| R1 - Shadow context assembly | Build profiles without injecting them into live agent prompts. | Context-domain implementation can emit candidate `ContextProfile` and policy decision records. | Shadow profiles show source authority, classification, freshness, trust score, provenance, and minimization metrics for at least one OPF workflow. | Profile over-retrieval, missing provenance, or stale mandatory context not detected. |
| R2 - Non-production enforcement | Enforce profile approval, policy denial, expired-context handling, HITL, and evidence attachment in dev/stage. | Harness integration can consume approved profiles and block denied profiles. | Automated runtime acceptance tests are enabled and pass for ECA-E2E-001 through ECA-E2E-005. | Any denied or expired context reaches model invocation, tool execution, memory write, or artifact completion. |
| R3 - Controlled production pilot | Apply ECA to selected low-risk OPF architecture workflows with monitoring. | CAB/ARB approves pilot scope, rollback path, dashboards, and evidence retention. | Pilot outputs include complete evidence packs, no stale mandatory context, no unapproved source use, and reviewed HITL outcomes. | Evidence gaps, false approvals, excessive HITL bypass requests, or policy-denied context leakage. |
| R4 - Full adoption | Make ECA mandatory for production-bound Agent1-Agent10 outputs. | R2 tests pass in CI; R3 pilot exit checks are accepted by Enterprise Architecture, Security/Compliance, Data Office, and SRE/Ops. | Production release gates reject missing profiles, denied policies, expired mandatory context, missing HITL approvals, or missing evidence packs. | Critical policy regression, unbounded retrieval, memory write bypass, or unresolved audit finding. |

## 12.5 Test Scaffolding Map

| Test Artifact | Status | Coverage |
| :--- | :--- | :--- |
| `EnterpriseContextAcceptanceCriteriaTest` | Active | Verifies this document keeps the required scenario IDs, rollout phases, release gates, and gap markers. |
| `EnterpriseContextRuntimeAcceptanceScaffoldTest` | Disabled scaffolding until end-to-end runtime enforcement is ready | Defines one JUnit placeholder each for context assembly, policy denial, expired context, HITL-required context, and evidence pack attachment. |

When the remaining runtime enforcement work lands, enable the disabled scaffolding and bind each placeholder to the concrete `ContextProfile`, policy, HITL, harness, memory, event, and artifact evidence APIs.

## 12.6 Known Gaps Outside This Task

These gaps are deliberately recorded instead of implemented here:

- Context-domain records and a basic assembly service are present, but the five ECA-E2E scenarios are not yet enabled as end-to-end runtime acceptance tests.
- The current policy adapter path is still compatibility-oriented; a concrete ABAC, DLP, prompt-injection, source allow-list, freshness, and trust-score policy adapter must replace any allow-all fallback before production.
- Harness integration has tool-call policy hooks, but pre-prompt context denial, memory-write denial, Kafka/event denial, and external side-effect denial still need end-to-end proof.
- Temporal HITL approval state for ECA context is not yet wired to durable workflow pauses.
- Generated HLD, LLD, DevSecOps, data, and SRE artifacts do not yet enforce evidence-pack attachment in code.
- Context quality metrics, drift events, and revalidation routing are not yet emitted as runtime telemetry.

## 12.7 Definition of Done

ECA adoption is done when:

- All five ECA-E2E scenarios have enabled automated tests in CI.
- A production-bound agent task cannot run without an approved, current `ContextProfile`.
- Policy denial and expired mandatory context fail closed before prompt assembly, tool execution, memory write, event publication, or external side effect.
- HITL-required context pauses durably and resumes only with valid approval evidence.
- Every material generated artifact includes a complete `ContextEvidencePack`.
- Rollout phase R4 exit checks are accepted by Enterprise Architecture, Security/Compliance, Data Office, SRE/Ops, and CAB/ARB.
