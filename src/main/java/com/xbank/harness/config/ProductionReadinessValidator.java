package com.xbank.harness.config;

import com.xbank.harness.core.harness.LlmModelProfile;
import com.xbank.harness.core.harness.ModelCatalogProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class ProductionReadinessValidator implements ApplicationRunner {

    private final Environment environment;
    private final ModelCatalogProperties modelCatalogProperties;
    private final String datasourcePassword;
    private final String redisPassword;
    private final String kafkaBootstrapServers;
    private final boolean validationEnabled;

    public ProductionReadinessValidator(
            Environment environment,
            ModelCatalogProperties modelCatalogProperties,
            @Value("${spring.datasource.password:}") String datasourcePassword,
            @Value("${spring.data.redis.password:}") String redisPassword,
            @Value("${spring.kafka.bootstrap-servers:}") String kafkaBootstrapServers,
            @Value("${harness.runtime.production-validation-enabled:true}") boolean validationEnabled) {
        this.environment = environment;
        this.modelCatalogProperties = modelCatalogProperties;
        this.datasourcePassword = datasourcePassword;
        this.redisPassword = redisPassword;
        this.kafkaBootstrapServers = kafkaBootstrapServers;
        this.validationEnabled = validationEnabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!validationEnabled || isLocalProfile()) {
            return;
        }

        List<String> violations = new ArrayList<>();
        requireNonBlank(datasourcePassword, "spring.datasource.password must be supplied outside local profile.", violations);
        requireNonBlank(redisPassword, "spring.data.redis.password must be supplied outside local profile.", violations);
        requireNonBlank(kafkaBootstrapServers, "spring.kafka.bootstrap-servers must be supplied outside local profile.", violations);
        if (containsLocalhost(kafkaBootstrapServers)) {
            violations.add("spring.kafka.bootstrap-servers must not point to localhost outside local profile.");
        }
        validateModelProfiles(violations);

        if (!violations.isEmpty()) {
            throw new IllegalStateException("Production readiness validation failed: " + String.join(" ", violations));
        }
    }

    private boolean isLocalProfile() {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> "local".equalsIgnoreCase(profile));
    }

    private void validateModelProfiles(List<String> violations) {
        List<LlmModelProfile> enabledProfiles = modelCatalogProperties.getProfiles().stream()
                .filter(LlmModelProfile::isEnabled)
                .toList();
        if (enabledProfiles.isEmpty()) {
            violations.add("At least one enabled llm.model-catalog profile is required outside local profile.");
            return;
        }
        for (LlmModelProfile profile : enabledProfiles) {
            String profileId = profile.getProfileId() == null || profile.getProfileId().isBlank()
                    ? "<unnamed>"
                    : profile.getProfileId();
            requireNonBlank(profile.getEndpointUrl(), "Enabled model profile " + profileId + " requires endpoint-url.", violations);
            requireNonBlank(profile.getApiKey(), "Enabled model profile " + profileId + " requires api-key.", violations);
            requireNonBlank(profile.getModelName(), "Enabled model profile " + profileId + " requires model-name.", violations);
        }
    }

    private void requireNonBlank(String value, String message, List<String> violations) {
        if (value == null || value.isBlank()) {
            violations.add(message);
        }
    }

    private boolean containsLocalhost(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.toLowerCase();
        return normalized.contains("localhost") || normalized.contains("127.0.0.1");
    }
}
