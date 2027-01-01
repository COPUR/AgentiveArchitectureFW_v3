@XBF-28 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-28 @GH-11 @kaneo-backlog
Feature: Reconcile GitHub epic issue #11 for the governed v3 pilot backlog (EA-Agentive-Platform)
  As the product owner of Agentive Enterprise Architecture
  I want GitHub P0 epic issue #11 linked to all ten child backlog issues (#1 through #10) and their canonical Kaneo XBF cards with explicit priority, workstream, release gate, source documents, and validation evidence
  So that G1 Governed Core controls complete before G2 Bounded Pilot expansion proceeds, and read-only reconciliation reports exact delivery progress to the product owner with zero direct GitHub mutations

  @happy @epic-linking @reconcile
  Scenario: Epic issue #11 links all ten child issues #1 through #10 to their canonical Kaneo XBF cards with required metadata
    Given the canonical December 2026 reconciliation mapping for epic issue #11 (XBF-28) covering child issues #1 through #10
    When PilotEpicReconcilerService evaluates the repository BACKLOG.md, executable Gherkin features, and child backlog definitions
    Then all ten child issues (#1->XBF-19, #2->XBF-22, #3->XBF-23, #4->XBF-24, #5->XBF-25, #6->XBF-26, #7->XBF-16, #8->XBF-18, #9->XBF-27, #10->XBF-17) are linked without duplicates
    And every child item carries a valid priority, workstream, release gate (G1 through G4), source document reference, and evidence state
    And issue #7 is reconciled directly against XBF-16 as a linked duplicate without spawning an extra card

  @happy @negative @g1-gate
  Scenario: G1 Governed Core must complete before capability expansion advances to G2 Bounded Pilot
    Given G1 Governed Core contains issue #1 (XBF-19), issue #8 (XBF-18), and issue #10 (XBF-17)
    When PilotEpicBacklogPolicy evaluates progression to G2 Bounded Pilot while issue #8 or issue #10 remains open
    Then G2 expansion is blocked fail-closed with explicit blocking child issue numbers
    And when all G1 items (#1, #8, #10) are marked RECONCILED_DONE with verifiable validation evidence, progression to G2 Bounded Pilot is allowed

  @negative @fail-closed
  Scenario: Missing child links, duplicate issues, fabricated completion without evidence, or non-zero GitHub writes fail closed
    Given a pilot epic input that omits a child issue, duplicates an issue number, leaves priority or workstream blank, marks a child RECONCILED_DONE without validation evidence, or attempts direct GitHub writes
    When PilotEpicBacklogPolicy or EpicReconciliationReport validates the input
    Then validation fails closed with an explicit IllegalArgumentException and writes zero partial state

  @happy @idempotency @reconcile @telemetry
  Scenario: Read-only epic issue #11 reconciliation is deterministic, performs zero GitHub writes, and emits anonymized telemetry
    Given GitHub issue #11 is open while G1 through G4 child issues have a mix of RECONCILED_DONE (#1, #2, #7) and open children
    When PilotEpicReconcilerService runs reconciliation twice against the repository root
    Then both runs return identical HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN reports with zero GitHub write calls
    And when all ten child issues are verified RECONCILED_DONE with evidence, the verdict transitions to RECOMMEND_CLOSE_TO_PO with zero GitHub writes
    And anonymized DORA and token telemetry records the reconciliation without personal emails or host paths
