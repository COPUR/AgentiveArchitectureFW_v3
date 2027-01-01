@XBF-33 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-33 @kaneo-backlog
Feature: Governed 2026-12-25 Agentive Enterprise Architecture status standup and multi-session continuity audit
  As the Product Owner assistant facilitating the 2026-12-25 status standup on behalf of owner
  I want owning agents to post 4-line replies to their active WIP cards, idle squads to post to XBF-33, and the multi-session continuity audit to detect stale WIP cards, persistent blockers, verified PR counts, and unresponsive actors across the 2026-12-10 to 2026-12-25 cadence
  So that every 2026-12-25 status update enforces [OPS-RULES] with verifiable PR+SHA evidence, explicit "bulunamadı" markers for missing evidence, zero Done transitions, zero fabricated decisions, and anonymized telemetry

  @happy @standup @continuity
  Scenario: 2026-12-25 standup routes WIP replies to WIP cards, routes idle squads to XBF-33, and computes multi-session continuity across 2026-12-10 through 2026-12-25
    Given standup sessions "2026-12-10" (XBF-30), "2026-12-11" (XBF-31), "2026-12-15" (XBF-32), and "2026-12-25" (XBF-33) registered under facilitator role "po-assistant"
    When "chief-xbf" continues WIP card "XBF-28" with verified PR+SHA evidence, "squad-security" reports a persistent blocker on "XBF-18", and "squad-data" reports no WIP ("yok")
    Then WIP replies route to "XBF-28" and "XBF-18", the idle squad routes to "XBF-33", and Done transitions remain 0
    And the continuity report across "2026-12-15" to "2026-12-25" flags "XBF-28" as stale WIP (>= 7 days), lists the persistent blocker on "XBF-18", counts verified PRs per actor, and marks silent expected actors as "bulunamadı"

  @negative @ops-rules @fail-closed
  Scenario: OPS-RULES violations, inverted date windows, invalid stale thresholds, and unregistered dates fail closed without mutating state
    Given a registered 2026-12-25 standup session on card "XBF-33"
    When a reply requests a Done transition, fabricates a decision, omits verifiable PR+SHA evidence, or leaks PII/host paths, or continuity reporting receives inverted dates, a non-positive stale threshold, an empty roster, or an unknown session date
    Then each invalid operation fails closed with an explicit error code or IllegalArgumentException and writes zero partial records

  @idempotency @telemetry @debt-verification
  Scenario: Re-submitting an identical 2026-12-25 standup reply is idempotent, continuity audits emit anonymized telemetry, and Gate A debt specs stay free of boilerplate
    Given a recorded 2026-12-25 standup reply for "chief-xbf" on "XBF-28"
    When the identical reply is submitted again and the multi-session continuity report runs via StandupSessionRegistryService
    Then the duplicate reply returns "IDEMPOTENT_NOOP" with zero duplicate comments and anonymized telemetry contains zero PII or host paths
