@XBF-22 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-22 @EAF-US-012 @EAF-US-013 @EAF-US-015 @kaneo-backlog
Feature: Governed Flyway migrations, pgvector embedding port, typed domain contracts, and GitHub issue #2 reconciliation
  As the data architecture owner of Agentive Enterprise Architecture
  I want reproducible Flyway migrations with non-local ddl-auto validation, a hexagonal pgvector embedding port that blocks mock adapters in production, typed domain contracts for PRD/BIAN/LLD/Compliance/TRA/RTM artifacts, and read-only reconciliation of GitHub issue #2
  So that database schemas, vector compliance retrieval, and domain artifact contracts are governed fail-closed across every environment

  @happy @flyway @schema-baseline
  Scenario: Flyway migrations and non-local schema governance enforce validated migrations and block mock adapters in production
    Given Flyway migrations V1 through V4 exist on the classpath for regulatory rules, isolated accounts and CDE cards, audit and TRA tables, and seeded compliance fixtures
    When DataSchemaGovernanceValidator evaluates production profile configuration with ddl-auto validate, flyway enabled, and non-mock adapters
    Then validation passes with zero schema or profile violations
    And application.yml defaults ddl-auto to validate with Flyway enabled outside the local profile

  @negative @flyway @fail-closed
  Scenario: Production profile rejects ddl-auto update, disabled Flyway, or mock adapters fail-closed
    Given a non-local production profile configured with ddl-auto update, flyway disabled, or a LocalMock or LocalDeterministic adapter
    When DataSchemaGovernanceValidator evaluates the runtime configuration and active adapters
    Then validation fails closed with an explicit IllegalStateException and writes zero partial state

  @happy @pgvector @hexagonal
  Scenario: VectorRuleAdapter maps 1536-dimensional pgvector embeddings through EmbeddingPort and returns typed RegulatoryRuleMatch results
    Given EmbeddingPort produces a validated 1536-dimensional EmbeddingVector and RegulatoryRuleRepository returns matching regulatory rule entities
    When VectorRuleAdapter retrieves relevant regulatory rules for an Open Finance schema context
    Then it queries RegulatoryRuleRepository with a 1536-dimensional PGvector-compatible vector literal
    And returns typed RegulatoryRuleMatch records containing rule code, framework, severity, and description
    And LocalDeterministicEmbeddingAdapter is restricted strictly to local and test profiles while RestEmbeddingAdapter serves non-local profiles

  @happy @negative @typed-contracts
  Scenario: Typed domain contracts and DataArtifactSchemaValidator validate PRD, BIAN, LLD, Compliance, TRA, and RTM artifacts
    Given typed domain records for PrdTaskContract, BianMappingContract, LldSchemaContract, ComplianceDecision, TraReport, and RtmEntryContract
    When ComplianceService evaluates a schema and DataArtifactSchemaValidator validates generated artifacts
    Then valid artifacts pass schema validation and ComplianceService returns typed ComplianceDecision verdicts
    And invalid artifacts such as cross-database foreign keys on CDE tables, wrong pgvector dimensions, or blank required fields fail closed with explicit validation errors

  @happy @idempotency @reconcile
  Scenario: Read-only GitHub issue #2 reconciliation produces deterministic RECOMMEND_CLOSE_TO_PO output with zero GitHub writes
    Given GitHub issue #2 is open while Flyway migrations V1 through V4, non-local ddl-auto validate, BACKLOG.md stories EAF-US-012, EAF-US-013, and EAF-US-015, and xbf_22.feature are verified
    When DataIssueReconciler evaluates the repository twice in read-only proposal mode
    Then both runs return identical RECOMMEND_CLOSE_TO_PO reports with zero GitHub write calls
    And missing migration, configuration, or backlog proof produces a SPLIT_REMAINING_WORK report listing every gap
