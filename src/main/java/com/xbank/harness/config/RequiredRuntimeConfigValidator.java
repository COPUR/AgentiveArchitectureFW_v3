package com.xbank.harness.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Component
public class RequiredRuntimeConfigValidator implements ApplicationRunner {

    private static final Set<String> BYPASS_PROFILES = Set.of("local", "test");
    private static final List<String> REQUIRED_PROPERTIES = List.of(
            "spring.datasource.url",
            "spring.datasource.username",
            "spring.datasource.password",
            "llm.provider.url",
            "llm.provider.apiKey"
    );

    private final Environment environment;

    public RequiredRuntimeConfigValidator(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        validateRequiredConfig();
    }

    public void validateRequiredConfig() {
        if (isBypassProfileActive()) {
            return;
        }

        List<String> missingProperties = REQUIRED_PROPERTIES.stream()
                .filter(property -> isBlank(environment.getProperty(property)))
                .toList();

        if (!missingProperties.isEmpty()) {
            throw new IllegalStateException(
                    "Missing required runtime configuration outside local/test profiles: "
                            + String.join(", ", missingProperties));
        }
    }

    private boolean isBypassProfileActive() {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(BYPASS_PROFILES::contains);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
