package com.xbank.harness.observability;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Red-first TDD tests for XBF-16 / EAF-US-024:
 * CI checks for Markdown relative links, PlantUML SVG/PNG synchronization,
 * and anonymized DORA/token telemetry.
 */
class CiGovernanceArtifactValidatorTest {

    private static final Path REPO_ROOT = Path.of("").toAbsolutePath();

    @Test
    void gherkinFeatureForXbf16ExistsWithTraceabilityAndScenarios() throws Exception {
        Path feature = REPO_ROOT.resolve("features/backlog/xbf_16.feature");
        assertTrue(Files.isRegularFile(feature), "features/backlog/xbf_16.feature must exist");
        String content = Files.readString(feature, StandardCharsets.UTF_8);
        assertTrue(content.contains("@XBF-16"));
        assertTrue(content.contains("@EAF-US-024"));
        assertTrue(content.contains("Markdown relative links"));
        assertTrue(content.contains("PlantUML SVG and PNG renders"));
        assertTrue(content.contains("Anonymized DORA and token telemetry"));
    }

    @Test
    void validatesAllRepositoryMarkdownRelativeLinksPass() throws Exception {
        CiGovernanceArtifactValidator validator = new CiGovernanceArtifactValidator();
        CiGovernanceArtifactValidator.LinkCheckReport report = validator.validateMarkdownLinks(REPO_ROOT);
        assertTrue(report.totalChecked() > 50, "Expected > 50 relative Markdown links in repo");
        assertTrue(report.passed(), "Broken Markdown links found: " + report.brokenLinks());
    }

    @Test
    void rejectsBrokenAndRootEscapingMarkdownLinks(@TempDir Path tempDir) throws Exception {
        Files.writeString(tempDir.resolve("existing.md"), "# ok\n", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("doc.md"), """
                # Guide
                [Valid](existing.md)
                [External](https://example.invalid/docs)
                [Anchor](#guide)
                ```markdown
                [IgnoredInFence](does-not-exist-in-fence.md)
                ```
                [Broken](missing-target.md)
                [Escape](../../etc/passwd)
                """, StandardCharsets.UTF_8);

        CiGovernanceArtifactValidator validator = new CiGovernanceArtifactValidator();
        CiGovernanceArtifactValidator.LinkCheckReport report = validator.validateMarkdownLinks(tempDir);
        assertFalse(report.passed());
        assertEquals(2, report.brokenLinks().size());
        assertTrue(report.brokenLinks().stream().anyMatch(s -> s.contains("missing-target.md")));
        assertTrue(report.brokenLinks().stream().anyMatch(s -> s.contains("../../etc/passwd")));
    }

    @Test
    void validatesAllRepositoryPlantUmlDiagramsAndSyncManifest() throws Exception {
        CiGovernanceArtifactValidator validator = new CiGovernanceArtifactValidator();
        Path manifest = REPO_ROOT.resolve("x_bank-core/puml-sync.sha256");
        assertTrue(Files.isRegularFile(manifest), "x_bank-core/puml-sync.sha256 manifest must exist");

        CiGovernanceArtifactValidator.DiagramSyncReport report =
                validator.validatePlantUmlSync(REPO_ROOT.resolve("x_bank-core"), manifest);
        assertEquals(9, report.totalDiagrams());
        assertTrue(report.passed(), "PlantUML sync issues: " + report.issues());
    }

    @Test
    void rejectsMissingCorruptOrOutOfSyncPlantUmlRenders(@TempDir Path tempDir) throws Exception {
        Path puml = tempDir.resolve("sample.puml");
        Files.writeString(puml, "@startuml\nA -> B\n@enduml\n", StandardCharsets.UTF_8);
        Path manifest = tempDir.resolve("puml-sync.sha256");
        Files.writeString(manifest, "0000000000000000000000000000000000000000000000000000000000000000  sample.puml\n",
                StandardCharsets.UTF_8);

        // Missing SVG and PNG + mismatched checksum
        CiGovernanceArtifactValidator validator = new CiGovernanceArtifactValidator();
        CiGovernanceArtifactValidator.DiagramSyncReport missingReport =
                validator.validatePlantUmlSync(tempDir, manifest);
        assertFalse(missingReport.passed());
        assertTrue(missingReport.issues().stream().anyMatch(s -> s.contains("sample.svg")));
        assertTrue(missingReport.issues().stream().anyMatch(s -> s.contains("sample.png")));
        assertTrue(missingReport.issues().stream().anyMatch(s -> s.contains("checksum mismatch")));

        // Corrupt SVG and corrupt PNG
        Files.writeString(tempDir.resolve("sample.svg"), "not-an-svg", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("sample.png"), "not-a-png", StandardCharsets.UTF_8);
        CiGovernanceArtifactValidator.DiagramSyncReport corruptReport =
                validator.validatePlantUmlSync(tempDir, manifest);
        assertFalse(corruptReport.passed());
        assertTrue(corruptReport.issues().stream().anyMatch(s -> s.contains("invalid SVG")));
        assertTrue(corruptReport.issues().stream().anyMatch(s -> s.contains("invalid PNG")));
    }

    @Test
    void validatesAnonymizedDoraTokenTelemetryAndRejectsEmptyInput() {
        CiGovernanceArtifactValidator validator = new CiGovernanceArtifactValidator();
        assertThrows(IllegalArgumentException.class, () -> validator.evaluateTelemetryArtifact(List.of()));

        var entry = new AnonymizedDoraTokenTelemetry.TelemetryEntry(
                "XBF-16",
                "ci_governance_agent",
                true,
                180L,
                false,
                0L,
                1200L,
                400L,
                150L,
                0.0125,
                "Checked /home/worker/repo and contact user@example.test"
        );
        CiGovernanceArtifactValidator.TelemetryGateReport gate =
                validator.evaluateTelemetryArtifact(List.of(entry));
        assertTrue(gate.passed());
        assertEquals(1, gate.summary().deploymentCount());
        assertEquals(1750L, gate.summary().totalTokens());
        assertTrue(gate.sanitizedNotes().stream().noneMatch(n -> n.contains("/home/worker/repo")));
        assertTrue(gate.sanitizedNotes().stream().noneMatch(n -> n.contains("user@example.test")));
    }

    @Test
    void ciWorkflowAndScriptsWireAllThreeGovernanceChecksAndAreIdempotent() throws Exception {
        String ciYaml = Files.readString(REPO_ROOT.resolve(".github/workflows/ci.yml"), StandardCharsets.UTF_8);
        assertTrue(ciYaml.contains("scripts/ci-governance-checks.py"));
        assertTrue(ciYaml.contains("--check-markdown"));
        assertTrue(ciYaml.contains("--check-puml-sync"));
        assertTrue(ciYaml.contains("--emit-telemetry-check"));

        String validateDiagrams = Files.readString(REPO_ROOT.resolve("scripts/validate-diagrams.sh"), StandardCharsets.UTF_8);
        assertTrue(validateDiagrams.contains("ci-governance-checks.py"));
        assertTrue(validateDiagrams.contains("--check-puml-sync"));

        CiGovernanceArtifactValidator validator = new CiGovernanceArtifactValidator();
        var r1 = validator.validateMarkdownLinks(REPO_ROOT);
        var r2 = validator.validateMarkdownLinks(REPO_ROOT);
        assertEquals(r1, r2);
    }
}
