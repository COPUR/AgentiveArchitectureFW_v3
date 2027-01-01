@XBF-32 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-32 @kaneo-backlog
Feature: Governed 2026-12-15 Agentive Enterprise Architecture status standup and roster audit
  As the Product Owner assistant facilitating the 2026-12-15 status standup on behalf of owner
  I want owning agents to post 4-line replies to their active WIP cards, idle squads to post to XBF-32, and the standup roster audit to track missing actors and active blockers
  So that every 2026-12-15 status update follows [OPS-RULES] with verifiable PR+SHA evidence, explicit "bulunamadı" markers for missing actors, zero Done transitions, and zero fabricated decisions

  @happy @standup @roster-audit
  Scenario: 2026-12-15 standup routes WIP replies, audits expected squad roster, surfaces blockers, and tracks carryover from 2026-12-11
    Given standup sessions "2026-12-10" (XBF-30), "2026-12-11" (XBF-31), and "2026-12-15" (XBF-32) registered under facilitator role "po-assistant"
    When "chief-xbf" continues WIP card "XBF-28" with a verified PR URL and commit SHA, "squad-security" reports an active blocker on "XBF-18", and "squad-data" reports no WIP ("yok")
    Then WIP replies route to "XBF-28" and "XBF-18", the idle squad routes to "XBF-32", and Done transitions remain 0
    And the 2026-12-15 roster audit marks unresponsive expected actors as "bulunamadı", surfaces active blockers by card, and records "XBF-28" as carried over from 2026-12-11

  @negative @ops-rules @fail-closed
  Scenario: OPS-RULES violations, unregistered session dates, and invalid roster inputs fail closed without mutating state
    Given a registered 2026-12-15 standup session on card "XBF-32"
    When a reply requests a Done transition, fabricates a decision, omits verifiable PR+SHA evidence, or leaks PII/host paths, or a roster audit receives an empty roster or unknown session date
    Then each invalid operation fails closed with an explicit error code or IllegalArgumentException and writes zero partial records

  @idempotency @telemetry
  Scenario: Re-submitting an identical 2026-12-15 standup reply is idempotent and roster audits emit anonymized telemetry
    Given a recorded 2026-12-15 standup reply for "chief-xbf" on "XBF-28"
    When the identical reply is submitted again and the active standup roster audit runs
    Then the duplicate reply returns "IDEMPOTENT_NOOP" with zero duplicate comments and telemetry records zero PII or host paths
