@XBF-31 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-31 @kaneo-backlog
Feature: Governed 2026-12-11 status standup session registry, cross-day carryover delta, and OPS-RULES guardrails
  As the Product Owner and PO assistant coordinating consecutive daily standups for Agentive Enterprise Architecture
  I want the 2026-12-11 standup (XBF-31) managed alongside prior standup sessions (2026-12-10 / XBF-30) with WIP card routing, 4-line evidence checks, cross-day carryover tracking, and anonymized telemetry
  So that consecutive daily standups stay auditable, deterministic, free of fabricated decisions or Done transitions, and compliant with OPS-RULES

  @routing @wip @happy
  Scenario: Owning agent with an active WIP card posts its 2026-12-11 reply to its own WIP card while idle squads post to XBF-31
    Given a standup session registry initialized with sessions "2026-12-10" ("XBF-30") and "2026-12-11" ("XBF-31") facilitated by role "po-assistant"
    When actor "chief-xbf" holding WIP card "XBF-28" submits a 2026-12-11 reply with PR URL "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37" and head SHA "81f6422"
    Then the reply is accepted with code "ALLOWED" and routed to target card "XBF-28" with 0 Done transitions
    When actor "squad-data" holding no WIP card submits a 2026-12-11 reply with "yok" for prior work and "bulunamadı" for blockers
    Then the reply is accepted with code "ALLOWED" and routed to standup card "XBF-31"

  @carryover @delta @happy
  Scenario: Cross-day carryover delta compares 2026-12-10 and 2026-12-11 without fabricating missing updates
    Given actor "chief-xbf" reported on "XBF-28" on "2026-12-10" and updated "XBF-28" on "2026-12-11"
    And actor "squad-security" reported on "XBF-18" on "2026-12-10" but has not yet replied on "2026-12-11"
    When the carryover delta from "2026-12-10" to "2026-12-11" is computed
    Then "XBF-28" appears in continued WIP cards, "squad-security" appears in missing actors marked "bulunamadı", and Done transitions remain 0

  @negative @ops-rules @fail-closed
  Scenario: Unregistered dates, invalid ISO dates, duplicate sessions, Done transitions, unverified claims, and PII fail closed
    Given a standup session registry enforcing OPS-RULES and strict anonymity
    When a caller submits a reply to an unregistered standup date "2026-12-99" or attempts to register a duplicate session for "2026-12-11"
    Then the operation fails closed with an explicit error and writes no partial state
    When an actor requests a Done transition, submits unverified claims without PR+SHA, fabricates a decision, or includes an email or "/home/" path
    Then the reply is rejected fail-closed with zero recorded comments

  @idempotency @telemetry
  Scenario: Re-submitting an identical 2026-12-11 reply is idempotent and emits anonymized DORA/token telemetry
    Given actor "chief-xbf" has already submitted a valid 2026-12-11 standup reply for "XBF-28"
    When actor "chief-xbf" submits the identical reply again for "2026-12-11"
    Then the service returns "IDEMPOTENT_NOOP" without duplicating comments or audit entries
    And anonymized DORA and token telemetry records the standup check with zero PII leakage
