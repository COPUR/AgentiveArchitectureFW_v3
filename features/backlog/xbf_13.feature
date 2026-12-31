@XBF-13 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-13 @EAF-US-025 @kaneo-backlog
Feature: Upgrade Spring Boot to 4.1.x (Spring Framework 7) for native Java 25 LTS bytecode
  As an architecture harness maintainer
  I want spring-boot-starter-parent upgraded from 3.2.3 to 4.1.x on Java 25 LTS (--release 25, Temurin 25)
  So that native Java 25 classfiles compile, pass Spring component scanning, and repackage cleanly without ASM version errors

  @happy
  Scenario: Native Java 25 classfiles compile and pass Spring Boot 4.1.x component scanning
    Given the Maven project targets Java 25 (--release 25) under spring-boot-starter-parent 4.1.x
    When compiled application classfiles are inspected and scanned with Spring ClassPathScanningCandidateComponentProvider
    Then Spring Boot reports version 4.1.x and Spring Framework reports version 7.x
    And compiled classes carry JVM classfile major version 69 (Java 25)
    And Spring component scanning discovers managed controllers, services, and configurations without ASM errors

  @happy
  Scenario: Build, container, and CI descriptors align on Java 25 LTS and Spring Boot 4.1.x
    Given pom.xml, Dockerfile, and .github/workflows/ci.yml define the build and runtime toolchain
    When the descriptors are verified against the EAF-US-025 upgrade policy
    Then pom.xml declares spring-boot-starter-parent 4.1.x, java.version 25, and enforcer minimum Java 25
    And Dockerfile and .github/workflows/ci.yml target Temurin 25

  @negative
  Scenario: Legacy bytecode major versions, corrupt class headers, or pre-4.1 Spring versions fail closed
    Given classfile bytes with Java 21 major version 65, an invalid classfile magic header, or Spring Boot 3.2.3 / Spring Framework 6.1.4 versions
    When RuntimeBytecodeComplianceValidator evaluates those inputs
    Then it fails closed with an explicit IllegalArgumentException and writes no partial state

  @idempotency
  Scenario: Repeated bytecode compliance checks and Spring component scans produce identical results
    Given compiled Java 25 application classes under com.xbank.harness
    When RuntimeBytecodeComplianceValidator and Spring component scanning execute twice in succession
    Then both runs report identical classfile major version 69 and the exact same sorted set of discovered candidate components
