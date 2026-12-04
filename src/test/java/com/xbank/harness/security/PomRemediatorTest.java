package com.xbank.harness.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PomRemediatorTest {

    private final PomRemediator remediator = new PomRemediator();

    @Test
    void returnsFalseWhenPomFileDoesNotExist(@TempDir Path tempDir) {
        Path missing = tempDir.resolve("missing-pom.xml");
        assertFalse(remediator.injectSanitizationDependency(missing.toString()));
    }

    @Test
    void returnsTrueWithoutModifyingPomWhenSanitizerAlreadyPresent(@TempDir Path tempDir) throws Exception {
        Path pom = tempDir.resolve("pom.xml");
        String original = """
                <project>
                    <dependencies>
                        <dependency>
                            <groupId>com.googlecode.owasp-java-html-sanitizer</groupId>
                            <artifactId>owasp-java-html-sanitizer</artifactId>
                        </dependency>
                    </dependencies>
                </project>
                """;
        Files.writeString(pom, original);

        assertTrue(remediator.injectSanitizationDependency(pom.toString()));
        assertEquals(original, Files.readString(pom));
    }

    @Test
    void injectsSanitizerDependencyBeforeClosingDependenciesTag(@TempDir Path tempDir) throws Exception {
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

        assertTrue(remediator.injectSanitizationDependency(pom.toString()));
        String updated = Files.readString(pom);
        assertTrue(updated.contains("owasp-java-html-sanitizer"));
        assertTrue(updated.indexOf("owasp-java-html-sanitizer") < updated.indexOf("</dependencies>"));
    }

    @Test
    void returnsFalseWhenPomHasNoDependenciesClosingTag(@TempDir Path tempDir) throws Exception {
        Path pom = tempDir.resolve("pom.xml");
        Files.writeString(pom, "<project><artifactId>demo</artifactId></project>");

        assertFalse(remediator.injectSanitizationDependency(pom.toString()));
    }
}
