package com.xbank.harness.config;

import com.xbank.harness.core.harness.LlmModelProfile;
import com.xbank.harness.core.harness.ModelCatalogProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProductionReadinessValidatorTest {

    @Test
    void skipsValidationForLocalProfile() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("local");
        ProductionReadinessValidator validator = new ProductionReadinessValidator(
                environment,
                new ModelCatalogProperties(),
                "",
                "",
                "localhost:9092",
                true);

        assertDoesNotThrow(() -> validator.run(null));
    }

    @Test
    void failsClosedOutsideLocalProfileWhenSecretsAndModelProfilesAreMissing() {
        MockEnvironment environment = new MockEnvironment();
        ProductionReadinessValidator validator = new ProductionReadinessValidator(
                environment,
                new ModelCatalogProperties(),
                "",
                "",
                "localhost:9092",
                true);

        assertThrows(IllegalStateException.class, () -> validator.run(null));
    }

    @Test
    void passesOutsideLocalProfileWhenRequiredConfigurationIsPresent() {
        MockEnvironment environment = new MockEnvironment();
        ModelCatalogProperties properties = new ModelCatalogProperties();
        properties.setProfiles(List.of(enabledProfile()));
        ProductionReadinessValidator validator = new ProductionReadinessValidator(
                environment,
                properties,
                "db-secret",
                "redis-secret",
                "b-1.msk.example:9098",
                true);

        assertDoesNotThrow(() -> validator.run(null));
    }

    private LlmModelProfile enabledProfile() {
        LlmModelProfile profile = new LlmModelProfile();
        profile.setProfileId("frontier");
        profile.setEndpointUrl("https://llm-gateway.example/v1/chat/completions");
        profile.setApiKey("secret");
        profile.setModelName("configured-model");
        profile.setEnabled(true);
        return profile;
    }
}
