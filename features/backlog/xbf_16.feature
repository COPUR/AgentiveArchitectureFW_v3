@XBF-16 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-16 @EAF-US-024 @kaneo-backlog
Feature: Automate CI checks for Markdown relative links, PlantUML SVG/PNG synchronization, and anonymized DORA/token telemetry
  As the Enterprise Architecture Governance team
  I want automated CI checks for Markdown relative links, PlantUML SVG/PNG synchronization, and anonymized DORA/token telemetry
  So that documentation drift, stale diagrams, and PII telemetry leaks fail CI deterministically before merge

  @happy @markdown-links
  Scenario: Valid repository Markdown relative links pass governance validation
    Given all tracked Markdown files in COPUR/AgentiveArchitectureFW_v3
    When the Markdown relative link validator scans outside fenced code blocks
    Then zero broken or repository-escaping relative links are reported

  @negative @markdown-links
  Scenario: Broken or root-escaping Markdown relative link fails closed
    Given a Markdown document referencing a missing file or a path escaping the repository root
    When the Markdown relative link validator runs
    Then validation fails with an explicit error listing the offending file, line, and target

  @happy @plantuml-sync
  Scenario: PlantUML SVG and PNG renders match the synchronized checksum manifest
    Given all PlantUML source files under x_bank-core and their recorded checksum manifest
    When the PlantUML synchronization validator inspects every diagram
    Then each .puml source has valid non-empty .svg and .png renders matching its manifest SHA-256

  @negative @plantuml-sync
  Scenario: Missing, corrupt, or out-of-sync PlantUML renders fail closed
    Given a .puml source whose .svg or .png render is missing, corrupt, or modified without updating the manifest
    When the PlantUML synchronization validator runs
    Then validation fails closed with the exact diagram path and failure reason

  @happy @telemetry @anonymity
  Scenario: Anonymized DORA and token telemetry gate enforces logical roles and scrubs PII
    Given DORA deployment and token telemetry entries keyed by logical role and card key
    When the anonymized telemetry CI gate evaluates the batch
    Then PII and host paths are scrubbed, DORA metrics and token totals are summarized deterministically, and zero personal identifiers remain

  @idempotency @ci-workflow
  Scenario: CI workflow executes Markdown, PlantUML sync, and telemetry checks idempotently
    Given .github/workflows/ci.yml and scripts/ci-governance-checks.py
    When the governance checks are executed twice against the same repository tree
    Then both runs produce identical pass verdicts without modifying tracked files
