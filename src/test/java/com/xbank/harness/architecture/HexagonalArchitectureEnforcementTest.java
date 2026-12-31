package com.xbank.harness.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.xbank.harness.agents.Agent1Ingestion;
import com.xbank.harness.agents.tools.JiraConnector;
import com.xbank.harness.openfinance.adapter.in.web.HealthController;
import com.xbank.harness.services.RulesEngine;
import io.temporal.workflow.WorkflowInterface;
import jakarta.persistence.Entity;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.description.annotation.AnnotationDescription;
import net.bytebuddy.description.modifier.Visibility;
import net.bytebuddy.implementation.FixedValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that {@link HexagonalArchitectureTest} rules actively reject violations rather than passing vacuously.
 */
class HexagonalArchitectureEnforcementTest {

    @TempDir
    Path tempDir;

    @Test
    void rejectsDomainClassImportingSpringFramework() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.ingestion.domain.SpringViolatingDomain")
                .annotateType(AnnotationDescription.Builder.ofType(Service.class).build())
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.domainPackagesMustNotDependOnFrameworkPackages.check(classes));
        assertRealViolation(error, "SpringViolatingDomain");
    }

    @Test
    void rejectsDomainClassImportingJakartaPersistence() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.compliance.domain.JpaViolatingDomain")
                .annotateType(AnnotationDescription.Builder.ofType(Entity.class).build())
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.domainPackagesMustNotDependOnFrameworkPackages.check(classes));
        assertRealViolation(error, "JpaViolatingDomain");
    }

    @Test
    void rejectsDomainClassImportingTemporalSdk() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .makeInterface()
                .name("com.xbank.harness.orchestration.domain.TemporalViolatingDomain")
                .annotateType(AnnotationDescription.Builder.ofType(WorkflowInterface.class).build())
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.domainPackagesMustNotDependOnFrameworkPackages.check(classes));
        assertRealViolation(error, "TemporalViolatingDomain");
    }

    @Test
    void rejectsLegacyAgentAnnotatedAsSpringService() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.agents.SpringRegisteredLegacyAgent")
                .annotateType(AnnotationDescription.Builder.ofType(Service.class).build())
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.legacyAgentsAndServicesMustNotBeAnnotatedAsSpringBeans.check(classes));
        assertRealViolation(error, "SpringRegisteredLegacyAgent");
    }

    @Test
    void rejectsLegacyServiceAnnotatedAsSpringComponent() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.services.SpringRegisteredLegacyService")
                .annotateType(AnnotationDescription.Builder.ofType(Component.class).build())
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.legacyAgentsAndServicesMustNotBeAnnotatedAsSpringBeans.check(classes));
        assertRealViolation(error, "SpringRegisteredLegacyService");
    }

    @Test
    void rejectsSpringBeanFactoryMethodReturningLegacyAgentOrService() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.config.LegacyBeanRegistrationConfig")
                .defineMethod("legacyAgent", Agent1Ingestion.class, Visibility.PUBLIC)
                .intercept(FixedValue.nullValue())
                .annotateMethod(AnnotationDescription.Builder.ofType(Bean.class).build())
                .defineMethod("legacyRulesEngine", RulesEngine.class, Visibility.PUBLIC)
                .intercept(FixedValue.nullValue())
                .annotateMethod(AnnotationDescription.Builder.ofType(Bean.class).build())
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.springBeanFactoryMethodsMustNotReturnLegacyClasses.check(classes));
        assertRealViolation(error, "LegacyBeanRegistrationConfig");
        assertTrue(error.getMessage().contains("legacyAgent"));
        assertTrue(error.getMessage().contains("legacyRulesEngine"));
    }

    @Test
    void rejectsDeprecatedToolUnderAgentsSubpackageAnnotatedAsSpringBean() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.agents.tools.DeprecatedLegacyTool")
                .annotateType(AnnotationDescription.Builder.ofType(Deprecated.class).build())
                .annotateType(AnnotationDescription.Builder.ofType(Service.class).build())
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.deprecatedClassesInLegacyRootPackagesMustNotBeSpringBeans.check(classes));
        assertRealViolation(error, "DeprecatedLegacyTool");
    }

    @Test
    void rejectsDomainClassDependingOnAdapterLayer() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.openfinance.domain.AdapterCoupledDomain")
                .defineField("controller", HealthController.class, Visibility.PRIVATE)
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.domainPackagesMustNotDependOnOuterLayers.check(classes));
        assertRealViolation(error, "AdapterCoupledDomain");
    }

    @Test
    void rejectsActiveProductionClassDependingOnLegacyAgent() throws Exception {
        new ByteBuddy(ClassFileVersion.JAVA_V25)
                .subclass(Object.class)
                .name("com.xbank.harness.orchestration.ActiveLegacyCoupledService")
                .defineField("legacyAgent", Agent1Ingestion.class, Visibility.PRIVATE)
                .make()
                .saveIn(tempDir.toFile());

        JavaClasses classes = importSyntheticClasses();
        AssertionError error = assertThrows(AssertionError.class, () ->
                HexagonalArchitectureTest.activeProductionCodeMustNotDependOnLegacyAgentsOrServices.check(classes));
        assertRealViolation(error, "ActiveLegacyCoupledService");
    }

    @Test
    void allowsActiveHarnessToolBeansUnderAgentsToolsPackage() {
        JavaClasses classes = new ClassFileImporter().importClasses(JiraConnector.class);
        assertFalse(classes.isEmpty(), "Expected JiraConnector to be imported");
        assertDoesNotThrow(() ->
                HexagonalArchitectureTest.legacyAgentsAndServicesMustNotBeAnnotatedAsSpringBeans
                        .allowEmptyShould(true)
                        .check(classes));
    }

    private JavaClasses importSyntheticClasses() {
        JavaClasses classes = new ClassFileImporter().importPath(tempDir);
        assertFalse(classes.isEmpty(), "Expected synthetic Java 25 test class to be imported from " + tempDir);
        return classes;
    }

    private void assertRealViolation(AssertionError error, String expectedClassSimpleName) {
        String message = error.getMessage();
        assertTrue(message != null && message.contains(expectedClassSimpleName),
                () -> "Expected violation message to reference " + expectedClassSimpleName + " but was: " + message);
        assertFalse(message.contains("failed to check any classes"),
                () -> "Rule failed vacuously instead of detecting violation: " + message);
    }
}
