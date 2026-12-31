package com.xbank.harness.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Red-first TDD tests for XBF-29:
 * High Maven CVE remediation (owasp-java-html-sanitizer >= 20260101.1, jasperreports >= 7.0.7),
 * 40-char commit-SHA GitHub Actions pinning, @sha256:<64-hex> Dockerfile base image pinning,
 * and dependency feature-adoption record enforcement.
 */
class SupplyChainSecurityVerifierTest {

    @TempDir
    Path tempDir;

    private final SupplyChainSecurityVerifier verifier = new SupplyChainSecurityVerifier();

    @Test
    void gherkinFeatureFileExistsWithExecutableScenariosAndZeroBoilerplate() throws Exception {
        Path featurePath = Path.of("features/backlog/xbf_29.feature");
        assertTrue(Files.isRegularFile(featurePath), "features/backlog/xbf_29.feature must exist");
        String text = Files.readString(featurePath, StandardCharsets.UTF_8);
        assertTrue(text.contains("@XBF-29"));
        assertTrue(text.contains("CVE-2025-66021"));
        assertTrue(text.contains("CVE-2026-6009"));
        assertTrue(text.contains("CVE-2026-24400"));
        assertTrue(text.contains("SupplyChainSecurityVerifier"));
        assertFalse(text.contains("is implemented as described"));
    }

    @Test
    void liveRepositoryPassesAllSupplyChainAndFeatureAdoptionGatesIdempotently() throws Exception {
        SupplyChainSecurityVerifier.AuditReport first = verifier.verifyRepository(Path.of("."));
        SupplyChainSecurityVerifier.AuditReport second = verifier.verifyRepository(Path.of("."));

        assertEquals(first, second, "Supply-chain audit must be deterministic and idempotent");
        assertTrue(first.passed(), () -> "Repository failed supply-chain security gate: " + first.violations());
        assertTrue(first.violations().isEmpty());
        assertEquals("20260101.1", first.resolvedVersions().get("owasp-java-html-sanitizer"));
        assertEquals("7.0.7", first.resolvedVersions().get("jasperreports"));
    }

    @Test
    void pomRemediatorInjectsPatchedOwaspHtmlSanitizerVersion() throws Exception {
        Path pom = tempDir.resolve("pom.xml");
        Files.writeString(pom, """
                <project>
                    <dependencies>
                        <dependency>
                            <groupId>org.springframework.boot</groupId>
                            <artifactId>spring-boot-starter-web</artifactId>
                        </dependency>
                    </dependencies>
                </project>
                """);

        PomRemediator remediator = new PomRemediator();
        assertTrue(remediator.injectSanitizationDependency(pom.toString()));
        String updated = Files.readString(pom, StandardCharsets.UTF_8);
        assertTrue(updated.contains("<version>20260101.1</version>"),
                "PomRemediator must inject patched owasp-java-html-sanitizer 20260101.1, not vulnerable 20240325.1");
        assertFalse(updated.contains("20240325.1"));
    }

    @Test
    void failsClosedOnVulnerableDependenciesUnpinnedActionsUnpinnedDockerfileOrMissingAdoptionDoc() throws Exception {
        // Empty repo fails closed listing missing files
        SupplyChainSecurityVerifier.AuditReport emptyReport = verifier.verifyRepository(tempDir);
        assertFalse(emptyReport.passed());
        assertTrue(emptyReport.violations().size() >= 4);

        // Populate candidate repo with vulnerable versions + unpinned @v4 actions + unpinned Dockerfile + incomplete doc
        Files.createDirectories(tempDir.resolve(".github/workflows"));
        Files.createDirectories(tempDir.resolve("docs/security"));

        Files.writeString(tempDir.resolve("pom.xml"), """
                <project>
                  <dependencies>
                    <dependency>
                      <groupId>net.sf.jasperreports</groupId>
                      <artifactId>jasperreports</artifactId>
                      <version>6.21.0</version>
                    </dependency>
                    <dependency>
                      <groupId>com.googlecode.owasp-java-html-sanitizer</groupId>
                      <artifactId>owasp-java-html-sanitizer</artifactId>
                      <version>20240325.1</version>
                    </dependency>
                  </dependencies>
                </project>
                """);

        Files.writeString(tempDir.resolve(".github/workflows/ci.yml"), """
                name: CI
                jobs:
                  validate:
                    runs-on: ubuntu-latest
                    steps:
                      - uses: actions/checkout@v4
                      - uses: actions/setup-java@v4
                """);

        Files.writeString(tempDir.resolve("Dockerfile"), """
                ARG BUILD_IMAGE=maven:3.9-eclipse-temurin-25-alpine
                ARG RUNTIME_IMAGE=eclipse-temurin:25-jre-alpine
                FROM ${BUILD_IMAGE} AS builder
                FROM ${RUNTIME_IMAGE} AS runtime
                """);

        Files.writeString(tempDir.resolve("docs/security/xbf-29-dependency-adoption-and-supply-chain.md"),
                "# Incomplete doc\n");

        SupplyChainSecurityVerifier.AuditReport bad = verifier.verifyRepository(tempDir);
        assertFalse(bad.passed());
        assertTrue(bad.violations().stream().anyMatch(v -> v.contains("jasperreports")));
        assertTrue(bad.violations().stream().anyMatch(v -> v.contains("owasp-java-html-sanitizer")));
        assertTrue(bad.violations().stream().anyMatch(v -> v.contains("actions/checkout@v4")));
        assertTrue(bad.violations().stream().anyMatch(v -> v.contains("BUILD_IMAGE")));
        assertTrue(bad.violations().stream().anyMatch(v -> v.contains("RUNTIME_IMAGE")));
        assertTrue(bad.violations().stream().anyMatch(v -> v.contains("CVE-2026-6009")));
    }

    @Test
    void directUnpinnedFromStageInDockerfileFailsClosedWhileScratchAndStageAliasPass() throws Exception {
        Files.createDirectories(tempDir.resolve(".github/workflows"));
        Files.createDirectories(tempDir.resolve("docs/security"));

        Files.writeString(tempDir.resolve("pom.xml"), """
                <project>
                  <dependencies>
                    <dependency>
                      <groupId>net.sf.jasperreports</groupId>
                      <artifactId>jasperreports</artifactId>
                      <version>7.0.7</version>
                    </dependency>
                    <dependency>
                      <groupId>com.googlecode.owasp-java-html-sanitizer</groupId>
                      <artifactId>owasp-java-html-sanitizer</artifactId>
                      <version>20260101.1</version>
                    </dependency>
                  </dependencies>
                </project>
                """);
        Files.writeString(tempDir.resolve(".github/workflows/ci.yml"), """
                jobs:
                  validate:
                    steps:
                      - uses: actions/checkout@11d5960a326750d5838078e36cf38b85af677262
                """);
        Files.writeString(tempDir.resolve("Dockerfile"), """
                FROM eclipse-temurin:25-jre-alpine AS base
                FROM base AS child
                FROM scratch
                """);
        Files.writeString(tempDir.resolve("docs/security/xbf-29-dependency-adoption-and-supply-chain.md"),
                "CVE-2025-66021 CVE-2025-10492 CVE-2026-6009 CVE-2026-24400 deserialization class filter 20260101.1 7.0.7 3.27.7");

        SupplyChainSecurityVerifier.AuditReport report = verifier.verifyRepository(tempDir);
        assertFalse(report.passed());
        assertEquals(1, report.violations().size(), () -> "Expected only direct FROM violation: " + report.violations());
        assertTrue(report.violations().get(0).contains("eclipse-temurin:25-jre-alpine"));
    }
}
