@XBF-30 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-30 @kaneo-backlog
Feature: Governed 2026-12-10 status standup reply routing, 4-line evidence validation, and OPS-RULES guardrails
  As the Product Owner and PO assistant coordinating the Agentive Enterprise Architecture tribe
  I want standup replies to follow the 4-line format, route to each agent's active WIP card (or XBF-30 when idle), and forbid unverified evidence, fabricated decisions, or Done transitions
  So that standup status reporting remains auditable, deterministic, anonymized, and compliant with OPS-RULES

  @routing @wip @happy
  Scenario: Owning agent with an active WIP card posts its 4-line standup reply to its own WIP card
    Given a status standup policy for date "2026-12-10" and standup card "XBF-30" facilitated by role "po-assistant"
    When actor "chief-xbf" holding WIP card "XBF-28" submits a 4-line standup reply with PR URL "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37" and head SHA "81f6422"
    Then the reply is accepted with code "ALLOWED" and routed to target card "XBF-28"
    And the formatted comment contains all four numbered Turkish standup lines with zero Done transitions

  @routing @no-wip @happy
  Scenario: Squad without an active WIP card posts its 4-line standup reply to standup card XBF-30
    Given a status standup policy for date "2026-12-10" and standup card "XBF-30"
    When actor "squad-platform" holding no WIP card submits a 4-line standup reply with "yok" for prior work and "bulunamadı" for blocker evidence
    Then the reply is accepted with code "ALLOWED" and routed to target card "XBF-30"
    And line 1 records "1. Tuttuğum kart: yok"

  @negative @evidence
  Scenario: Claiming work without a valid PR URL and hex head SHA fails closed unless marked yok or bulunamadı
    Given a status standup policy enforcing OPS-RULES evidence checks
    When actor "chief-xbf" submits a standup reply claiming "completed refactor" with no PR URL or head SHA
    Then the reply is rejected with code "UNVERIFIED_EVIDENCE_FORBIDDEN" and no comment is recorded
    When actor "chief-xbf" submits a PR URL "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37" with non-hex SHA "not-a-sha"
    Then the reply is rejected with code "UNVERIFIED_EVIDENCE_FORBIDDEN" and no comment is recorded

  @negative @ops-rules @done-forbidden
  Scenario: Standup replies cannot transition cards to Done or fabricate decisions
    Given a status standup policy where Done transitions and fabricated decisions are forbidden
    When actor "chief-xbf" submits a standup reply requesting a Done transition
    Then the reply is rejected with code "DONE_TRANSITION_FORBIDDEN_IN_STANDUP" and no comment is recorded
    When actor "chief-xbf" submits a standup reply containing a fabricated decision
    Then the reply is rejected with code "DECISION_FABRICATION_FORBIDDEN" and no comment is recorded

  @negative @anonymity
  Scenario: Standup replies leaking personal emails or host filesystem paths fail closed
    Given a status standup policy enforcing strict anonymity
    When an actor submits a standup reply containing an email address or "/home/" host path
    Then the reply is rejected with code "PII_LEAK_FORBIDDEN" and no partial state is written

  @idempotency @telemetry
  Scenario: Re-submitting an identical standup reply is idempotent and emits anonymized telemetry
    Given actor "chief-xbf" has already submitted a valid standup reply for "XBF-28"
    When actor "chief-xbf" submits the exact same standup reply again
    Then the policy returns an idempotent "IDEMPOTENT_NOOP" result without duplicating comments or audit entries
    And anonymized DORA and token telemetry records the standup check without PII leakage
