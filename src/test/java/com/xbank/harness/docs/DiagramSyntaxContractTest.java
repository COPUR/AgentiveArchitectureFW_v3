package com.xbank.harness.docs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DiagramSyntaxContractTest {

    @Test
    void allCoreDiagramsUseCanonicalIncludesAndCleanDirectives() throws IOException {
        Path diagramsDir = Path.of("x_bank-core");
        assertTrue(Files.isDirectory(diagramsDir), "x_bank-core directory must exist");

        List<Path> pumlFiles;
        try (Stream<Path> stream = Files.list(diagramsDir)) {
            pumlFiles = stream.filter(p -> p.toString().endsWith(".puml")).sorted().toList();
        }
        assertFalse(pumlFiles.isEmpty(), "Expected .puml files in x_bank-core");

        for (Path puml : pumlFiles) {
            String content = Files.readString(puml);
            String trimmed = content.trim();
            assertTrue(trimmed.startsWith("@start"), () -> puml + " must start with @start");
            assertTrue(
                    trimmed.endsWith("@enduml") || trimmed.endsWith("@endmindmap"),
                    () -> puml + " must end with @enduml or @endmindmap");
            assertFalse(
                    content.contains("!include <c4/"),
                    () -> puml + " must use canonical uppercase !include <C4/...>");
            assertFalse(
                    content.contains("!theme plain"),
                    () -> puml + " must not rely on !theme plain unsupported by older PlantUML packages");
        }
    }

    @Test
    void ciWorkflowPinsModernPlantumlJarWithSha256Verification() throws IOException {
        Path ciWorkflow = Path.of(".github/workflows/ci.yml");
        assertTrue(Files.exists(ciWorkflow), ".github/workflows/ci.yml must exist");
        String yaml = Files.readString(ciWorkflow);

        assertFalse(
                yaml.contains("apt-get install -y graphviz plantuml"),
                "CI must not install Ubuntu's outdated apt plantuml 1.2020.2 without C4 stdlib");
        assertTrue(yaml.contains("plantuml-1.2026.7.jar"), "CI must pin plantuml-1.2026.7.jar");
        assertTrue(yaml.contains("sha256sum"), "CI must verify PlantUML JAR checksum via sha256sum");
    }
}
