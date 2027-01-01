@XBF-9 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-9 @EAF-US-007 @kaneo-backlog
Feature: Align IngestionService BIAN domain classifier with Consumer Account and Card Authorization service domains
  As an X-Bank enterprise architect and orchestration agent
  I want IngestionService to classify PRD requirements using a typed BIAN Service Domain enum with token-boundary rules
  So that Account Balance, Card Authorization, and Open Finance Consent flows map deterministically to their BIAN Control Records without substring false-positives

  @happy @bian-mapping
  Scenario: Account Balance, Card Auth, and Open Finance Consent flows map to typed BIAN Service Domains
    Given "IngestionService" uses the typed "IngestionBianDomain" classifier instead of raw substring matching
    When PRD requirements for Account Balance, Card Auth, and Open Finance Consent flows are classified
    Then Account Balance requirements map to "CONSUMER_ACCOUNT" with control record "ConsumerAccountFacility" and data domain "CURRENT_ACCOUNT"
    And Card Auth requirements map to CDE-scoped "CARD_AUTHORIZATION" with control record "CardTransactionAuthorization" and data domain "CARD_AUTHORIZATION"
    And Open Finance Consent requirements map to "OPEN_FINANCE_CONSENT" with control record "CustomerAccessConsent" and data domain "OPEN_FINANCE_CONSENT"

  @negative @substring-guard
  Scenario: Token-boundary classifier rejects substring false-positives, blank inputs, and ambiguous multi-domain PRDs
    Given candidate PRDs containing accidental substrings such as "discard", "placard", or "unaccountable", blank text, or conflicting multi-domain scope
    When "IngestionService.classify" evaluates each candidate PRD
    Then every invalid, unmatched, or multi-domain ambiguous PRD fails closed with an "IllegalArgumentException"

  @idempotency
  Scenario: Repeated BIAN classification of the same PRD requirement is deterministic and side-effect free
    Given a valid PRD requirement for Consumer Account balance inquiry or Card Authorization
    When "IngestionService.classifyRequirement" runs repeatedly with the same identifier and content
    Then every invocation produces an identical "BianClassificationResult" and valid "BianMappingContract"
