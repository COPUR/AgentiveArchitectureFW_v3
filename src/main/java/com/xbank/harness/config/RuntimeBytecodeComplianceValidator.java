package com.xbank.harness.config;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Verifies that compiled application bytecode targets native Java 25 LTS (classfile major version 69)
 * and runs on Spring Boot 4.1.x / Spring Framework 7.x without ASM downgrade fallbacks (EAF-US-025).
 */
@Component
public class RuntimeBytecodeComplianceValidator {

    public static final int JAVA_25_MAJOR_VERSION = 69;
    private static final int CLASSFILE_HEADER_BYTES = 8;

    public record ComplianceReport(
            String springBootVersion,
            String springFrameworkVersion,
            int classFileMajorVersion,
            List<String> verifiedClasses) {
    }

    public ComplianceReport verifyRuntimeBaseline(
            String springBootVersion,
            String springFrameworkVersion,
            List<Class<?>> classesToVerify) {
        requireBoot41(springBootVersion);
        requireFramework7(springFrameworkVersion);
        if (classesToVerify == null || classesToVerify.isEmpty()) {
            throw new IllegalArgumentException("At least one compiled class must be provided for bytecode verification");
        }

        List<String> verified = new ArrayList<>(classesToVerify.size());
        for (Class<?> clazz : classesToVerify) {
            if (clazz == null) {
                throw new IllegalArgumentException("Class entry for bytecode verification must not be null");
            }
            int major = readClassFileMajorVersion(clazz);
            requireJava25MajorVersion(major, clazz.getName());
            verified.add(clazz.getName());
        }

        return new ComplianceReport(
                springBootVersion,
                springFrameworkVersion,
                JAVA_25_MAJOR_VERSION,
                List.copyOf(verified));
    }

    public int readClassFileMajorVersion(Class<?> clazz) {
        if (clazz == null) {
            throw new IllegalArgumentException("Class must not be null");
        }
        String resourcePath = "/" + clazz.getName().replace('.', '/') + ".class";
        try (InputStream in = clazz.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalArgumentException("Unable to locate compiled classfile resource: " + resourcePath);
            }
            byte[] header = in.readNBytes(CLASSFILE_HEADER_BYTES);
            return parseClassFileMajorVersion(header);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read classfile header for " + clazz.getName(), ex);
        }
    }

    public int parseClassFileMajorVersion(byte[] header) {
        if (header == null || header.length < CLASSFILE_HEADER_BYTES) {
            throw new IllegalArgumentException("Classfile header must contain at least 8 bytes");
        }
        int magic = ((header[0] & 0xFF) << 24)
                | ((header[1] & 0xFF) << 16)
                | ((header[2] & 0xFF) << 8)
                | (header[3] & 0xFF);
        if (magic != 0xCAFEBABE) {
            throw new IllegalArgumentException(
                    String.format("Invalid JVM classfile magic header: 0x%08X", magic));
        }
        return ((header[6] & 0xFF) << 8) | (header[7] & 0xFF);
    }

    public void requireJava25MajorVersion(int majorVersion, String className) {
        if (majorVersion != JAVA_25_MAJOR_VERSION) {
            throw new IllegalArgumentException(
                    "Expected Java 25 classfile major version " + JAVA_25_MAJOR_VERSION
                            + " for " + className + " but found " + majorVersion);
        }
    }

    private void requireBoot41(String version) {
        if (version == null || version.isBlank() || !version.startsWith("4.1.")) {
            throw new IllegalArgumentException("Spring Boot 4.1.x is required but found: " + version);
        }
    }

    private void requireFramework7(String version) {
        if (version == null || version.isBlank() || !version.startsWith("7.")) {
            throw new IllegalArgumentException("Spring Framework 7.x is required but found: " + version);
        }
    }
}
