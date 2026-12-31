package com.xbank.harness.integration.adapter.out.mock;

import com.xbank.harness.integration.application.port.out.DocumentationPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Deterministic local/test mock adapter for {@link DocumentationPort}.
 */
@Component
@Profile({"local", "test"})
public class LocalMockDocumentationAdapter implements DocumentationPort {

    @Override
    public String searchDocumentation(String pageTitle) {
        if (pageTitle == null || pageTitle.isBlank()) {
            throw new IllegalArgumentException("Documentation pageTitle must not be blank");
        }
        return "CONFLUENCE_DATA_FOR_" + pageTitle.trim().replace(" ", "_").toUpperCase(Locale.ROOT)
                + ": Architecture Document details.";
    }
}
