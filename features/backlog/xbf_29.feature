@XBF-29 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-29 @kaneo-backlog
Feature: Remediate High Maven CVEs, SHA-pin GitHub Actions, digest-pin Docker images, and enforce dependency feature-adoption gate
  As the DevSecOps and security owner of Agentive Enterprise Architecture
  I want vulnerable Maven dependencies upgraded behind a release-notes diff and feature-adoption gate, GitHub Actions pinned to immutable 40-character commit SHAs, and Dockerfile build and runtime base images pinned to immutable SHA-256 digests
  So that CVE-2025-66021, CVE-2025-10492, CVE-2026-6009, and CVE-2026-24400 are eliminated and supply-chain drift fails closed in CI

  @happy @sec-dep @maven
  Scenario: Maven dependencies and PomRemediator enforce patched owasp-java-html-sanitizer and jasperreports versions
    Given "pom.xml" declares "owasp-java-html-sanitizer" and "jasperreports" dependencies and "PomRemediator" injects missing HTML sanitization dependencies
    When "SupplyChainSecurityVerifier" audits "pom.xml" and "PomRemediator" injects the sanitizer dependency into an unpatched POM
    Then "owasp-java-html-sanitizer" resolves to at least "20260101.1" (remediating CVE-2025-66021) in both "pom.xml" and "PomRemediator"
    And "jasperreports" resolves to at least "7.0.7" (remediating CVE-2025-10492 and CVE-2026-6009)

  @happy @supply-chain @sha-pinning
  Scenario: GitHub Actions workflows and multi-stage Dockerfile pin every external action and base image by immutable digest
    Given ".github/workflows/ci.yml" and "Dockerfile" define CI steps and multi-stage container images
    When "SupplyChainSecurityVerifier" audits the repository tree
    Then every "uses:" step in ".github/workflows/ci.yml" is pinned to a 40-character lowercase hexadecimal commit SHA
    And every "FROM" and default image "ARG" in "Dockerfile" is pinned to an immutable "@sha256:" 64-character hexadecimal digest
    And "docs/security/xbf-29-dependency-adoption-and-supply-chain.md" documents the release-notes diff and feature-adoption decisions for JasperReports 7.0.7, OWASP Java HTML Sanitizer 20260101.1, and AssertJ 3.27.7 (CVE-2026-24400)

  @negative @fail-closed
  Scenario: SupplyChainSecurityVerifier fails closed on vulnerable dependency versions, floating action tags, unpinned Docker images, or missing adoption records
    Given a candidate repository tree containing vulnerable Maven coordinates, floating "@v4" workflow actions, unpinned Docker base images, or an incomplete feature-adoption record
    When "SupplyChainSecurityVerifier" audits the candidate repository tree
    Then verification fails closed reporting every violation without mutating repository files

  @idempotency
  Scenario: Re-running SupplyChainSecurityVerifier is deterministic and side-effect free
    Given a repository tree that satisfies all Maven CVE, action SHA-pinning, Docker digest-pinning, and feature-adoption checks
    When "SupplyChainSecurityVerifier" runs repeatedly against the same repository tree
    Then both runs produce an identical zero-violation audit report without creating or modifying files
