@XBF-19 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-19 @EAF-US-026 @kaneo-backlog
Feature: Reconcile GitHub issue #1 with BACKLOG.md and enforce runtime ContextProfile and ContextEvidencePack gates
  As the product owner of Agentive Enterprise Architecture
  I want GitHub issue #1 reconciled against verified BACKLOG.md evidence and executable runtime ContextProfile and ContextEvidencePack gates (ECA-E2E-001 through ECA-E2E-005)
  So that every production-bound harness run or material artifact fails closed on denied, expired, over-broad, unapproved HITL, or missing evidence context, and a read-only closure recommendation is delivered to the product owner with zero direct GitHub mutations

  @happy @eca-e2e-001 @context-assembly
  Scenario: Bounded ContextProfile assembles minimum necessary requirements and excludes unapproved or over-broad sources
    Given mixed business, governance, security, and integration ContextRequirements for a named business intent
    When EnterpriseContextGateService assembles a bounded ContextProfile
    Then unapproved sources and intent-mismatched over-broad requirements are excluded with explicit exclusion reasons
    And the resulting ContextProfile records owner, classification, freshness, trust score, provenance, allowed tools, and memory scope

  @negative @eca-e2e-002 @policy-denial
  Scenario: Policy-violating ContextProfile fails closed before prompt assembly, tool execution, or memory write
    Given a ContextRequirement with insufficient trust score, disallowed classification, or prompt-injection risk
    When AgentHarness executes a governed production-bound task
    Then execution fails closed before LLM prompt invocation, tool execution, memory write, or downstream side effect
    And an auditable policy denial decision is recorded

  @negative @eca-e2e-003 @expired-context
  Scenario: Expired mandatory context invalidates ContextProfile and opens owner revalidation
    Given a mandatory ContextRequirement whose validity window or freshness SLO has expired
    When EnterpriseContextGateService evaluates the ContextProfile for harness execution or artifact completion
    Then the ContextProfile is marked invalid, harness execution is blocked, and a revalidation requirement is recorded

  @happy @negative @eca-e2e-004 @hitl-approval
  Scenario: HITL-required sensitive context blocks harness execution until durable approval evidence is attached
    Given a ContextProfile containing PII, CDE, REGULATED_LFI, or AUDIT classified context requiring human approval
    When AgentHarness runs without durable CAB or ARB approval evidence
    Then execution blocks fail-closed in pending HITL state with zero LLM or tool calls
    And when valid durable approval evidence is attached, execution proceeds and embeds the approver reference in ContextEvidencePack

  @happy @negative @eca-e2e-005 @evidence-pack
  Scenario: Material HLD, LLD, DevSecOps, Data, SRE, CAB, and Release artifacts require a complete ContextEvidencePack
    Given a material architecture or release artifact generated from an approved ContextProfile
    When EnterpriseContextGateService validates artifact completion
    Then artifacts missing a complete ContextEvidencePack fail closed
    And artifacts carrying profile id, requirement ids, source provenance, policy decisions, HITL approvals, run metadata, quality metrics, and correlation id complete cleanly

  @happy @idempotency @reconcile
  Scenario: Read-only issue #1 reconciliation recommends closure to the product owner with zero GitHub writes and idempotent output
    Given GitHub issue #1 is open and BACKLOG.md records EAF-US-010, EAF-US-018, and EAF-US-026 as DONE with ECA-E2E-001..005 verified
    When EcaIssueReconciler evaluates BACKLOG.md and ECA gate evidence twice in read-only proposal mode
    Then both runs deterministically produce an identical RECOMMEND_CLOSE_TO_PO verdict with zero GitHub mutations
    And if any required story or ECA-E2E gate proof is missing, closure is rejected fail-closed with a split follow-up card proposal
