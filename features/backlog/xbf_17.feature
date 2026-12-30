@XBF-17 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-17 @kaneo-backlog
Feature: Reconcile GitHub issue #10 with BACKLOG.md for AI economy ledger persistence and governed metering telemetry
  As the product owner of Agentive Enterprise Architecture
  I want GitHub issue #10 reconciled against verified BACKLOG.md evidence and governed DORA/token telemetry
  So that completed economy ledger work is recommended for closure with auditable proof and zero direct GitHub mutations

  @happy @reconcile
  Scenario: Completed BACKLOG stories produce an evidence-backed closure recommendation without writing to GitHub
    Given GitHub issue #10 is open while BACKLOG.md records EAF-US-010 and EAF-US-018 as DONE with verified metering telemetry
    When the reconciliation check runs in read-only proposal mode
    Then it recommends closing issue #10 to the product owner with linked commit and test evidence
    And zero direct write calls are made to GitHub

  @negative @reconcile
  Scenario: Incomplete evidence or missing metering persistence blocks closure recommendation
    Given GitHub issue #10 is open and required governed metering evidence is missing
    When the reconciliation check runs
    Then it rejects closure with an explicit gap report and proposes splitting remaining work into a follow-up card

  @idempotency @reconcile
  Scenario: Re-running issue #10 reconciliation produces identical deterministic output
    Given the reconciliation check for issue #10 already ran on the same repository revision
    When the reconciliation check runs a second time
    Then the report is unchanged and no duplicate record or proposal is created
