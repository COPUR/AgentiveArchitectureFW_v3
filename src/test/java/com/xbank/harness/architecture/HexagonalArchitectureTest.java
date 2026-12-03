package com.xbank.harness.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

/**
 * Enforces hexagonal architecture boundaries and legacy quarantine rules (EAF-US-003 / XBF-8).
 */
@AnalyzeClasses(packages = "com.xbank.harness", importOptions = ImportOption.DoNotIncludeTests.class)
public class HexagonalArchitectureTest {

    @ArchTest
    public static final ArchRule domainPackagesMustNotDependOnFrameworkPackages =
            noClasses()
                    .that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                            "io.temporal.."
                    )
                    .because("Hexagonal domain.. packages must not import org.springframework.., jakarta.persistence.., or io.temporal.. (EAF-US-003)");

    @ArchTest
    public static final ArchRule domainPackagesMustNotDependOnOuterLayers =
            noClasses()
                    .that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..adapter..",
                            "..application..",
                            "..config.."
                    )
                    .because("Hexagonal domain.. packages must remain isolated from adapter, application, and configuration layers (EAF-US-003)");

    @ArchTest
    public static final ArchRule applicationPortsMustRemainFrameworkAndAdapterFree =
            noClasses()
                    .that().resideInAPackage("..application.port..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..adapter..",
                            "org.springframework..",
                            "jakarta.persistence..",
                            "io.temporal.."
                    )
                    .because("Hexagonal application ports must remain free of adapter, Spring, JPA, and Temporal dependencies (EAF-US-003)");

    @ArchTest
    public static final ArchRule applicationServicesMustNotDependOnAdaptersPersistenceOrTemporal =
            noClasses()
                    .that().resideInAPackage("..application.service..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..adapter..",
                            "jakarta.persistence..",
                            "io.temporal.."
                    )
                    .because("Application services must depend on ports/domain rather than concrete adapters, JPA entities, or Temporal SDK types (EAF-US-003)");

    @ArchTest
    public static final ArchRule legacyAgentsAndServicesMustNotBeAnnotatedAsSpringBeans =
            noClasses()
                    .that().resideInAnyPackage("com.xbank.harness.agents", "com.xbank.harness.services..")
                    .should().beAnnotatedWith(Component.class)
                    .orShould().beMetaAnnotatedWith(Component.class)
                    .because("Legacy agents/* and services/* classes must not be registered as Spring beans (EAF-US-003)");

    @ArchTest
    public static final ArchRule deprecatedClassesInLegacyRootPackagesMustNotBeSpringBeans =
            noClasses()
                    .that().resideInAnyPackage("com.xbank.harness.agents..", "com.xbank.harness.services..")
                    .and().areAnnotatedWith(Deprecated.class)
                    .should().beAnnotatedWith(Component.class)
                    .orShould().beMetaAnnotatedWith(Component.class)
                    .because("Deprecated classes under agents/* or services/* must not be registered as Spring beans (EAF-US-003)");

    @ArchTest
    public static final ArchRule springBeanFactoryMethodsMustNotReturnLegacyClasses =
            noMethods()
                    .that().areAnnotatedWith(Bean.class)
                    .or().areMetaAnnotatedWith(Bean.class)
                    .should().haveRawReturnType(
                            resideInAnyPackage("com.xbank.harness.agents", "com.xbank.harness.services..")
                    )
                    .allowEmptyShould(true)
                    .because("Spring @Bean factory methods must not register legacy agents/* or services/* classes (EAF-US-003)");

    @ArchTest
    public static final ArchRule activeProductionCodeMustNotDependOnLegacyAgentsOrServices =
            noClasses()
                    .that().resideOutsideOfPackages("com.xbank.harness.agents", "com.xbank.harness.services..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "com.xbank.harness.agents",
                            "com.xbank.harness.services.."
                    )
                    .because("Active managed harness and hexagonal modules must not depend on quarantined legacy agents/* or services/* classes (EAF-US-003)");
}
