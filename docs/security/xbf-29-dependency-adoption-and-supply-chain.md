# XBF-29 — Security Dependency Upgrades, Release-Notes Diff, Feature-Adoption Record & Supply-Chain Pinning

- **Traceability**: `XBF-29` / `UC-XBF-BACKLOG` / `XBF-FS-BACKLOG` / `XBF-F-29`
- **Gherkin Specification**: [`features/backlog/xbf_29.feature`](../../features/backlog/xbf_29.feature)
- **Automated Enforcement Gate**: [`SupplyChainSecurityVerifier.java`](../../src/main/java/com/xbank/harness/security/SupplyChainSecurityVerifier.java) & [`SupplyChainSecurityVerifierTest.java`](../../src/test/java/com/xbank/harness/security/SupplyChainSecurityVerifierTest.java)

---

## 1. Dependency Release-Notes Diff & Feature-Adoption Matrix

| Package & Version Diff | Advisories Remediated | Upstream Release-Notes Summary | Feature-Adoption Decision & Rationale |
| :--- | :--- | :--- | :--- |
| **`com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer`** `20240325.1` -> **`20260101.1`** (`AgentiveArchitectureFW_v3`) | **`CVE-2025-66021`** (`GHSA-g9gq-3pfx-2gw2`, HIGH) | Tightens HTML tag/element sanitization around raw-text `<style>` / `<noscript>` contexts so crafted payloads cannot bypass HTML escaping when policy allows styling or custom elements. | **Adopted**: Updated in both [`pom.xml`](../../pom.xml) and [`PomRemediator.java`](../../src/main/java/com/xbank/harness/security/PomRemediator.java) so automated POM remediation never injects the vulnerable `20240325.1` artifact. Supersedes stale Dependabot PR #13. |
| **`net.sf.jasperreports:jasperreports`** `6.21.0` -> **`7.0.7`** (`AgentiveArchitectureFW_v3`) | **`CVE-2025-10492`** (`GHSA-7c3f-cg9x-f3gr`, HIGH) & **`CVE-2026-6009`** (`GHSA-9wxq-mwqw-8hhg`, HIGH) | Introduces a built-in **deserialization class filter** blocking untrusted gadget chains during compiled report loading, adds a **URL whitelist filter** controlling external repository resource access, modularizes JasperReports 7.x artifact coordinates (`jasperreports-pdf`, `jasperreports-DataAdapter`, Jackson JRXML versioning), and upgrades transitive Bouncy Castle `1.84` / Log4j `2.25.4` / Commons Lang `3.20.0`. | **Adopted (Security Filters); Report Rendering Features Deferred**: Upgraded [`pom.xml`](../../pom.xml) to `7.0.7` to activate the deserialization class filter and repository URL whitelist filter by default. Legacy `SlideCompiler` remains `@Deprecated` and quarantined outside active Spring beans per ArchUnit rules (`HexagonalArchitectureTest`). Supersedes stale Dependabot PR #12. |
| **`org.assertj:assertj-core`** `3.22.0` -> **`3.27.7`** (`khala-game_v01`, test scope) | **`CVE-2026-24400`** (`GHSA-rqfh-9r24-8c9r`, HIGH) | Disables external DTD / external entity resolution inside AssertJ's XML comparison helpers (`isXmlEqualTo`) to prevent XML External Entity (XXE) injection on untrusted XML test inputs, while adding Java 21+ collection and exception assertion enhancements. | **Adopted**: Upgraded `<assertj.version>3.27.7</assertj.version>` in `khala-game_v01/pom.xml` behind a companion PR and feature-adoption record, keeping existing JUnit 5 / Quarkus assertions 100% compatible with hardened XXE defaults. |

---

## 2. CI Workflow & Container Supply-Chain Pinning

1. **GitHub Actions Commit-SHA Pinning ([`.github/workflows/ci.yml`](../../.github/workflows/ci.yml))**:
   - `actions/checkout@11d5960a326750d5838078e36cf38b85af677262` (`v4`)
   - `actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3` (`v4`)
   - Enforced continuously by `SupplyChainSecurityVerifier` (every external `uses:` reference must match `<owner>/<repo>@<40-hex-sha>`).
2. **Multi-Stage [`Dockerfile`](../../Dockerfile) Immutable Digest Pinning**:
   - `BUILD_IMAGE=maven:3.9-eclipse-temurin-25-alpine@sha256:781f1da87cd3d142e66e47cc149c4582a652fb7f574648206d1e956170c0dc90` (fixes non-existent unpinned `maven:3.9.9-eclipse-temurin-25-alpine` tag and pins the official multi-arch OCI index digest)
   - `RUNTIME_IMAGE=eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89`
   - Enforced continuously by `SupplyChainSecurityVerifier` (every external `FROM` or default `ARG` image reference must end with `@sha256:<64-hex>`).
