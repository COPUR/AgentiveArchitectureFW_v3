@XBF-38 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-38 @kaneo-backlog
Feature: Governed 2026-12-31 Agentive Enterprise Architecture year-end status standup, rollover handover, and anonymized DORA/token telemetry
  As the Product Owner assistant facilitating the 2026-12-31 year-end status standup on behalf of owner
  I want owning agents to post 4-line replies to their active WIP cards, idle squads to post to XBF-38, the standing card XBF-38 to remain non-closable, and the year-end rollover handover across 2026-12-03 through 2026-12-31 to carry forward open WIP cards, unresolved blockers, silent actors ("bulunamadı"), and anonymized DORA/token telemetry into 2027
  So that every 2026-12-31 update enforces [OPS-RULES] with verifiable PR+SHA evidence, zero Done transitions, zero fabricated decisions, and scrubbed telemetry without PII or host paths

  @happy @standup @year-end-handover @telemetry
  Scenario: 2026-12-31 standup routes WIP and idle replies, prevents closing XBF-38, and builds the 2027 year-end rollover handover with anonymized DORA/token telemetry
    Given standup sessions "2026-12-03" (XBF-7) through "2026-12-31" (XBF-38) registered under facilitator role "po-assistant"
    When "chief-xbf" reports verified PR+SHA progress on WIP card "XBF-28", "squad-security" reports an unresolved blocker on "XBF-18", and "squad-data" reports no WIP ("yok")
    Then WIP replies route to "XBF-28" and "XBF-18", the idle squad routes to "XBF-38", Done transitions remain 0, and closing "XBF-38" is refused
    And the year-end rollover handover for target year 2027 lists carried-over WIP cards ("XBF-18", "XBF-28"), unresolved blockers, silent expected actors marked "bulunamadı", and anonymized DORA/token telemetry totals with zero PII or host paths

  @negative @ops-rules @fail-closed
  Scenario: OPS-RULES violations, invalid rollover years, inverted windows, empty rosters, negative telemetry, and attempts to close XBF-38 fail closed
    Given a registered 2026-12-31 standup session on card "XBF-38"
    When a reply requests a Done transition, fabricates a decision, omits verifiable PR+SHA evidence, or leaks PII/host paths, or year-end handover receives an invalid rollover year (<= 2026), inverted dates, an empty roster, negative token/cost telemetry, or an attempt to close standing card "XBF-38"
    Then each invalid operation fails closed with an explicit error code or exception and writes zero partial records

  @idempotency @telemetry
  Scenario: Re-submitting an identical 2026-12-31 standup reply is idempotent and repeated year-end rollover handovers produce identical outputs
    Given a recorded 2026-12-31 standup reply for "chief-xbf" on "XBF-28"
    When the identical reply is submitted again and the year-end handover runs twice via StandupSessionRegistryService
    Then the duplicate reply returns "IDEMPOTENT_NOOP" with zero duplicate comments, both handover markdown reports match identically, and anonymized telemetry contains zero PII or host paths
