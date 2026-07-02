package com.xbank.harness.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequiredRuntimeConfigValidatorTest {

    @Test
    void skipsValidationForLocalProfile() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("local");

        RequiredRuntimeConfigValidator validator = new RequiredRuntimeConfigValidator(environment);

        assertDoesNotThrow(validator::validateRequiredConfig);
    }

    @Test
    void skipsValidationForTestProfile() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("test");

        RequiredRuntimeConfigValidator validator = new RequiredRuntimeConfigValidator(environment);

        assertDoesNotThrow(validator::validateRequiredConfig);
    }

    @Test
    void failsOutsideBypassProfilesWhenRequiredPropertiesAreMissing() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("openshift");

        RequiredRuntimeConfigValidator validator = new RequiredRuntimeConfigValidator(environment);

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                validator::validateRequiredConfig);

        assertTrue(error.getMessage().contains("spring.datasource.password"));
        assertTrue(error.getMessage().contains("llm.provider.url"));
        assertTrue(error.getMessage().contains("llm.provider.apiKey"));
    }

    @Test
    void acceptsCompleteRuntimeConfigurationOutsideBypassProfiles() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("openshift");
        environment.setProperty("spring.datasource.url", "jdbc:postgresql://postgres:5432/memory_banks");
        environment.setProperty("spring.datasource.username", "xbank_admin");
        environment.setProperty("spring.datasource.password", "managed-secret");
        environment.setProperty("llm.provider.url", "https://llm.internal/v1/chat/completions");
        environment.setProperty("llm.provider.apiKey", "managed-secret");

        RequiredRuntimeConfigValidator validator = new RequiredRuntimeConfigValidator(environment);

        assertDoesNotThrow(validator::validateRequiredConfig);
    }
}
