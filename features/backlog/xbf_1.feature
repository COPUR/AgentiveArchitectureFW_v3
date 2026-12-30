@XBF-1 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-1 @kaneo-backlog
Feature: Operating rules and anonymized DORA/token telemetry for Agentive Enterprise Architecture
  As the owner of the Agentive Enterprise Architecture tribe
  I want enforceable operating rules (card traceability, WIP limit, restricted Done column, PR+SHA evidence, protected main) and anonymized DORA/token telemetry
  So that every change obeys governance gates with zero PII leakage

  @rule-1 @happy @negative
  Scenario: Branch names and pull request titles must carry a valid card tag
    Given an operating rules policy requiring card traceability on branches and pull requests
    When a branch "feat/xbf_1-operating-rules" and pull request title "feat(xbf-1): enforce operating rules" are validated
    Then the policy accepts the change with verdict "ALLOWED"
    When a branch "misc/untracked-fix" without a card tag is validated
    Then the policy rejects the change with code "CARD_TAG_REQUIRED" and writes no partial state

  @rule-2 @wip @negative
  Scenario: Pull workflow enforces maximum WIP of 2 In Progress cards per actor
    Given actor "chief-xbf" has claimed "XBF-1" and "XBF-2" in status "Working" with WIP limit 2
    When actor "chief-xbf" attempts to claim a third concurrent card "XBF-3"
    Then the claim is rejected with code "WIP_LIMIT_EXCEEDED" and active WIP remains 2

  @rule-3 @final-column @negative
  Scenario: Final Done column can only be closed by ci-cd or product-owner roles
    Given card "XBF-1" is in column "In Review" with final columns restricted
    When role "agent" attempts to move "XBF-1" to "Done"
    Then the transition is rejected with code "FINAL_COLUMN_RESTRICTED"
    When role "ci-cd" moves "XBF-1" to "Done"
    Then the transition succeeds with verdict "ALLOWED"

  @rule-4 @review-evidence @negative
  Scenario: Moving to In Review requires a valid PR URL, head commit SHA, and structured audit comment
    Given card "XBF-1" is in column "In Progress"
    When moving "XBF-1" to "In Review" with PR URL "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/17", SHA "a1b2c3d4e5f67890", and structured comment fields
    Then the transition succeeds with verdict "ALLOWED"
    When moving "XBF-2" to "In Review" with a missing PR URL or non-hex SHA "not-a-sha"
    Then the transition is rejected with code "REVIEW_EVIDENCE_INCOMPLETE"

  @rule-5 @protected-main @negative
  Scenario: Direct pushes to main are forbidden
    Given protected branches include "main" and "master"
    When a direct push targets branch "main"
    Then the policy rejects the push with code "DIRECT_PUSH_TO_MAIN_FORBIDDEN"

  @telemetry @dora @tokens
  Scenario: Anonymized DORA and token telemetry aggregates delivery metrics without PII
    Given anonymized DORA and token telemetry records for logical role "chief-xbf" on card "XBF-1"
    When telemetry is recorded and aggregated
    Then deployment count, lead time, change failure rate, MTTR, and total tokens/cost are computed accurately
    And any raw email, filesystem path, or negative metric is rejected or scrubbed with zero PII leaked

  @idempotency
  Scenario: Re-applying an identical card claim or transition does not duplicate audit records
    Given card "XBF-1" has already been claimed by "chief-xbf"
    When "chief-xbf" submits the same claim for "XBF-1" again
    Then the policy returns an idempotent "ALLOWED" verdict with no duplicate audit entry
