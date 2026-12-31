package com.xbank.harness.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Enforces non-local Flyway schema governance and blocks mock/local-only adapters outside {@code local}/{@code test}.
 */
@Component
public class DataSchemaGovernanceValidator implements ApplicationRunner {

    private static final Set<String> BYPASS_PROFILES = Set.of("local", "test");
    private static final Set<String> ALLOWED_NON_LOCAL_DDL_MODES = Set.of("validate", "none");

    private final Environment environment;
    private final Collection<?> registeredAdapters;

    @Autowired
    public DataSchemaGovernanceValidator(Environment environment, ApplicationContext context) {
        this(environment, context.getBeansWithAnnotation(Component.class).values());
    }

    public DataSchemaGovernanceValidator(Environment environment, Collection<?> registeredAdapters) {
        this.environment = Objects.requireNonNull(environment, "environment must not be null.");
        this.registeredAdapters = registeredAdapters == null ? List.of() : List.copyOf(registeredAdapters);
    }

    @Override
    public void run(ApplicationArguments args) {
        validateGovernance();
    }

    public void validateGovernance() {
        if (isBypassProfileActive()) {
            return;
        }

        String ddlAuto = environment.getProperty("spring.jpa.hibernate.ddl-auto", "validate").trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_NON_LOCAL_DDL_MODES.contains(ddlAuto)) {
            throw new IllegalStateException(
                    "Unsafe spring.jpa.hibernate.ddl-auto='" + ddlAuto
                            + "' outside local/test profiles; expected 'validate' or 'none' with Flyway migrations.");
        }

        String flywayEnabled = environment.getProperty("spring.flyway.enabled", "true").trim().toLowerCase(Locale.ROOT);
        if ("false".equals(flywayEnabled)) {
            throw new IllegalStateException(
                    "spring.flyway.enabled must not be false outside local/test profiles.");
        }

        List<String> forbiddenAdapters = registeredAdapters.stream()
                .filter(Objects::nonNull)
                .map(bean -> bean.getClass().getSimpleName())
                .filter(name -> name.startsWith("LocalMock") || name.startsWith("LocalDeterministic"))
                .distinct()
                .sorted()
                .toList();

        if (!forbiddenAdapters.isEmpty()) {
            throw new IllegalStateException(
                    "Local/mock adapters cannot be active outside local/test profiles: "
                            + String.join(", ", forbiddenAdapters));
        }
    }

    private boolean isBypassProfileActive() {
        return Arrays.stream(environment.getActiveProfiles())
                .anyMatch(BYPASS_PROFILES::contains);
    }
}
