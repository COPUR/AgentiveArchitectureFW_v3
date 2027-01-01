@XBF-7 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-7 @kaneo-backlog
Feature: Governed 2026-12-03 Agentive Enterprise Architecture genesis tribe status standup and read-only GitHub evidence audit
  As the Product Owner assistant facilitating the 2026-12-03 tribe standup on behalf of owner
  I want squad agents to post 4-line status replies to their assigned WIP cards, idle squads to post to XBF-7, XBF-7 to remain strictly non-closable, and PR+SHA evidence to be audited via read-only GitHub snapshots anchored in UTC+3
  So that the inaugural 2026-12-03 tribe standup enforces [OPS-RULES] with zero fabricated decisions, zero Done transitions, zero mutating gh calls, explicit "bulunamadı" markers for unverified claims, and anonymized DORA/token telemetry

  @happy @standup @readonly-gh-audit
  Scenario: 2026-12-03 tribe standup routes WIP replies, routes idle squads to XBF-7, and audits read-only gh PR+SHA evidence in UTC+3
    Given the inaugural standup session "2026-12-03" on non-closable standing card "XBF-7" registered under facilitator role "po-assistant"
    When "chief-xbf" reports a PR+SHA confirmed by the read-only gh snapshot on WIP card "XBF-10", "squad-runtime" reports an unconfirmed PR+SHA on "XBF-11", and "squad-data" reports no active WIP ("yok")
    Then WIP replies route to "XBF-10" and "XBF-11", the idle squad routes to "XBF-7", and Done transitions remain 0
    And the read-only evidence audit in "UTC+3" confirms "readOnlyVerified" is true, "writeOperationsCount" is 0, "standupCardClosable" is false, records "chief-xbf" as verified, flags "squad-runtime" as "bulunamadı", and lists "squad-data" under no-work-reported actors

  @negative @non-closable @fail-closed
  Scenario: Attempting to close XBF-7, violating OPS-RULES, or passing invalid read-only audit invariants fails closed
    Given the registered non-closable 2026-12-03 tribe status card "XBF-7"
    When a caller attempts to close "XBF-7", submits a Done transition, fabricates a decision, omits verifiable PR+SHA evidence, leaks PII or host paths, or constructs a non-read-only evidence audit
    Then each invalid operation fails closed with an explicit error code or exception and writes zero partial records

  @idempotency @telemetry
  Scenario: Re-submitting an identical 2026-12-03 standup reply is idempotent and emits anonymized DORA/token telemetry
    Given a recorded 2026-12-03 standup reply for "chief-xbf" on "XBF-10"
    When the identical reply is submitted again and the read-only evidence audit runs via StandupSessionRegistryService
    Then the duplicate reply returns "IDEMPOTENT_NOOP" with zero duplicate comments and anonymized telemetry contains zero PII or host paths
