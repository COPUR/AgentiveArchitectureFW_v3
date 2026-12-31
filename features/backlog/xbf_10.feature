@XBF-10 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-10 @EAF-US-008 @kaneo-backlog
Feature: Hexagonal outbound ports and profile-scoped adapters for Jira, Confluence, Alfabet CMDB, and Jama traceability
  As an architecture harness maintainer
  I want JiraConnector, ConfluenceConnector, AlfabetClient, and Jama traceability behind pure domain outbound ports
  So that local profiles run deterministic mock adapters and non-local profiles invoke Twelve-Factor REST adapters cleanly

  @local-mock @happy
  Scenario: Local profile binds outbound connectors to deterministic mock adapters behind domain ports
    Given the application runs under the "local" or "test" Spring profile
    When JiraConnector, ConfluenceConnector, AlfabetClient, and JamaTraceabilityConnector execute valid tool inputs
    Then each connector delegates through IssueTrackerPort, DocumentationPort, CmdbPort, or TraceabilityPort to its local mock adapter
    And deterministic ticket, documentation, topology, and Jama trace results are returned

  @rest-adapter @happy
  Scenario: Non-local profile activates Twelve-Factor REST adapters for outbound integrations
    Given the application runs outside the "local" and "test" profiles with configured REST base URLs
    When RestIssueTrackerAdapter, RestDocumentationAdapter, RestCmdbAdapter, and RestTraceabilityAdapter handle port calls
    Then each adapter sends the expected HTTP request to its configured endpoint with authorization headers

  @negative
  Scenario: Blank tool inputs or unconfigured non-local REST endpoints fail closed
    Given a blank ticket title, blank search title, blank CMDB domain, blank Jama reference, or missing REST base URL
    When an outbound port or REST adapter is invoked
    Then it fails closed with an explicit IllegalArgumentException or IllegalStateException and writes no partial state

  @idempotency
  Scenario: Re-linking an identical Jama requirement trace does not create duplicate entries
    Given Jama requirement "EAF-US-008" is already linked to artifact "PR-29"
    When TraceabilityPort links "EAF-US-008" to "PR-29" a second time
    Then the identical trace result is returned and the recorded link count remains 1
