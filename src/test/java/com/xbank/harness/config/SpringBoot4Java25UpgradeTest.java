package com.xbank.harness.config;

import com.xbank.harness.Application;
import com.xbank.harness.governance.application.service.OperatingRulesService;
import com.xbank.harness.openfinance.adapter.in.web.AccountBalanceController;
import com.xbank.harness.openfinance.adapter.in.web.CardAuthorizationController;
import com.xbank.harness.security.CdeVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.SpringBootVersion;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.SpringVersion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Executable acceptance tests for XBF-13 / EAF-US-025:
 * Spring Boot 4.1.x (Spring Framework 7) with native Java 25 (--release 25, major version 69)
 * classfile compilation, ASM-safe Spring component scanning, and toolchain descriptor alignment.
 */
class SpringBoot4Java25UpgradeTest {

    private static final int JAVA_25_CLASSFILE_MAJOR = 69;

    @Test
    void runsOnSpringBoot41AndSpringFramework7() {
        String bootVersion = SpringBootVersion.getVersion();
        String frameworkVersion = SpringVersion.getVersion();

        assertNotNull(bootVersion, "SpringBootVersion must be resolvable");
        assertNotNull(frameworkVersion, "SpringVersion must be resolvable");
        assertTrue(bootVersion.startsWith("4.1."),
                () -> "Expected Spring Boot 4.1.x but found " + bootVersion);
        assertTrue(frameworkVersion.startsWith("7."),
                () -> "Expected Spring Framework 7.x but found " + frameworkVersion);

        RuntimeBytecodeComplianceValidator validator = new RuntimeBytecodeComplianceValidator();
        RuntimeBytecodeComplianceValidator.ComplianceReport report = validator.verifyRuntimeBaseline(
                bootVersion,
                frameworkVersion,
                List.of(
                        Application.class,
                        SecurityConfig.class,
                        AccountBalanceController.class,
                        CardAuthorizationController.class,
                        OperatingRulesService.class,
                        CdeVerifier.class
                ));
        assertEquals(JAVA_25_CLASSFILE_MAJOR, report.classFileMajorVersion());
        assertEquals(6, report.verifiedClasses().size());
    }

    @Test
    void compiledApplicationClassesUseNativeJava25ClassfileMajorVersion69() {
        RuntimeBytecodeComplianceValidator validator = new RuntimeBytecodeComplianceValidator();
        for (Class<?> clazz : List.of(
                Application.class,
                SecurityConfig.class,
                AccountBalanceController.class,
                CardAuthorizationController.class,
                OperatingRulesService.class,
                CdeVerifier.class
        )) {
            int major = validator.readClassFileMajorVersion(clazz);
            assertEquals(JAVA_25_CLASSFILE_MAJOR, major,
                    () -> "Expected Java 25 classfile major version 69 for " + clazz.getName() + " but found " + major);
        }
    }

    @Test
    void springComponentScanningParsesJava25BytecodeWithoutAsmErrorsAndIsIdempotent() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(true);

        Set<String> firstScan = scanPackages(scanner, List.of(
                "com.xbank.harness.openfinance",
                "com.xbank.harness.governance",
                "com.xbank.harness.security",
                "com.xbank.harness.integration",
                "com.xbank.harness.config"
        ));
        Set<String> secondScan = scanPackages(scanner, List.of(
                "com.xbank.harness.openfinance",
                "com.xbank.harness.governance",
                "com.xbank.harness.security",
                "com.xbank.harness.integration",
                "com.xbank.harness.config"
        ));

        assertEquals(firstScan, secondScan, "Repeated Spring component scanning must be idempotent");
        assertTrue(firstScan.contains(AccountBalanceController.class.getName()));
        assertTrue(firstScan.contains(CardAuthorizationController.class.getName()));
        assertTrue(firstScan.contains(SecurityConfig.class.getName()));
        assertTrue(firstScan.contains(CdeVerifier.class.getName()));
        assertTrue(firstScan.contains(OperatingRulesService.class.getName()));
    }

    @Test
    void buildContainerAndCiDescriptorsTargetSpringBoot41AndJava25Lts() throws IOException {
        String pom = Files.readString(Path.of("pom.xml"));
        String dockerfile = Files.readString(Path.of("Dockerfile"));
        String ciWorkflow = Files.readString(Path.of(".github/workflows/ci.yml"));

        assertTrue(pom.contains("<artifactId>spring-boot-starter-parent</artifactId>"));
        assertTrue(pom.matches("(?s).*<artifactId>spring-boot-starter-parent</artifactId>\\s*<version>4\\.1\\.\\d+</version>.*"),
                "pom.xml must declare spring-boot-starter-parent 4.1.x");
        assertTrue(pom.contains("<java.version>25</java.version>"), "pom.xml must set java.version to 25");
        assertTrue(pom.contains("<version>[25,)</version>"), "maven-enforcer-plugin must enforce Java 25+");

        assertTrue(dockerfile.contains("temurin-25"), "Dockerfile build stage must use Temurin 25");
        assertTrue(dockerfile.contains("eclipse-temurin:25-jre"), "Dockerfile runtime stage must use Temurin 25 JRE");

        assertTrue(ciWorkflow.contains("java-version: \"25\""), "ci.yml must run on Temurin Java 25");
    }

    @Test
    void failsClosedOnLegacyBytecodeInvalidClassHeaderOrPreBoot41Versions() {
        RuntimeBytecodeComplianceValidator validator = new RuntimeBytecodeComplianceValidator();

        byte[] java21Header = new byte[]{(byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE, 0x00, 0x00, 0x00, 65};
        assertEquals(65, validator.parseClassFileMajorVersion(java21Header));
        assertThrows(IllegalArgumentException.class, () -> validator.requireJava25MajorVersion(65, "LegacyClass"));

        byte[] badMagic = new byte[]{0x00, 0x01, 0x02, 0x03, 0x00, 0x00, 0x00, 69};
        assertThrows(IllegalArgumentException.class, () -> validator.parseClassFileMajorVersion(badMagic));
        assertThrows(IllegalArgumentException.class, () -> validator.parseClassFileMajorVersion(new byte[]{1, 2, 3}));
        assertThrows(IllegalArgumentException.class, () -> validator.parseClassFileMajorVersion(null));

        assertThrows(IllegalArgumentException.class, () ->
                validator.verifyRuntimeBaseline("3.2.3", "7.0.12", List.of(Application.class)));
        assertThrows(IllegalArgumentException.class, () ->
                validator.verifyRuntimeBaseline("4.1.4", "6.1.4", List.of(Application.class)));
        assertThrows(IllegalArgumentException.class, () ->
                validator.verifyRuntimeBaseline(null, "7.0.12", List.of(Application.class)));
        assertThrows(IllegalArgumentException.class, () ->
                validator.verifyRuntimeBaseline("4.1.4", " ", List.of(Application.class)));
        assertThrows(IllegalArgumentException.class, () ->
                validator.verifyRuntimeBaseline("4.1.4", "7.0.12", List.of()));
    }

    private Set<String> scanPackages(
            ClassPathScanningCandidateComponentProvider scanner,
            List<String> basePackages) {
        return basePackages.stream()
                .flatMap(pkg -> scanner.findCandidateComponents(pkg).stream())
                .map(BeanDefinition::getBeanClassName)
                .collect(Collectors.toSet());
    }
}
