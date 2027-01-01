@XBF-36 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-36 @kaneo-backlog
Feature: Governed 2026-12-30 Agentive Enterprise Architecture status standup and cadence scorecard
  As the Product Owner assistant facilitating the 2026-12-30 status standup on behalf of owner
  I want owning agents to post 4-line replies to their active WIP cards, idle squads to post to XBF-36, and the cadence scorecard to summarize WIP vs idle routing, verified PR+SHA evidence, chronic blockers, and unresponsive actors across 2026-12-10 through 2026-12-30
  So that every 2026-12-30 status update enforces [OPS-RULES] with verifiable PR+SHA evidence, explicit "bulunamadı" markers for missing evidence, zero Done transitions, zero fabricated decisions, and anonymized telemetry

  @happy @standup @cadence-scorecard
  Scenario: 2026-12-30 standup routes WIP replies, routes idle squads to XBF-36, and computes the full cadence scorecard
    Given standup sessions "2026-12-10" (XBF-30), "2026-12-11" (XBF-31), "2026-12-15" (XBF-32), "2026-12-25" (XBF-33), and "2026-12-30" (XBF-36) registered under facilitator role "po-assistant"
    When "chief-xbf" reports verified PR+SHA progress on WIP card "XBF-28", "squad-security" reports a chronic blocker on "XBF-18" across multiple sessions, and "squad-data" reports no WIP ("yok")
    Then WIP replies route to "XBF-28" and "XBF-18", the idle squad routes to "XBF-36", and Done transitions remain 0
    And the cadence scorecard across "2026-12-10" to "2026-12-30" tallies WIP vs idle replies, counts verified PR+SHA evidence vs missing evidence, surfaces chronic blockers on "XBF-18", and marks silent expected actors as "bulunamadı"

  @negative @ops-rules @fail-closed
  Scenario: OPS-RULES violations, inverted cadence windows, invalid scorecard invariants, and empty rosters fail closed
    Given a registered 2026-12-30 standup session on card "XBF-36"
    When a reply requests a Done transition, fabricates a decision, omits verifiable PR+SHA evidence, or leaks PII/host paths, or cadence scoring receives inverted dates, an empty roster, or an unregistered session date
    Then each invalid operation fails closed with an explicit error code or IllegalArgumentException and writes zero partial records

  @idempotency @telemetry
  Scenario: Re-submitting an identical 2026-12-30 standup reply is idempotent and cadence scorecards emit anonymized telemetry
    Given a recorded 2026-12-30 standup reply for "chief-xbf" on "XBF-28"
    When the identical reply is submitted again and the cadence scorecard runs via StandupSessionRegistryService
    Then the duplicate reply returns "IDEMPOTENT_NOOP" with zero duplicate comments and anonymized telemetry contains zero PII or host paths
