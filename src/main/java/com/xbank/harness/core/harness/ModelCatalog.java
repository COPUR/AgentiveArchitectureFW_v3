package com.xbank.harness.core.harness;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ModelCatalog {

    private final ModelCatalogProperties properties;
    private final String legacyEndpointUrl;
    private final String legacyApiKey;
    private final String legacyModelName;

    public ModelCatalog(
            ModelCatalogProperties properties,
            @Value("${llm.provider.url:}") String legacyEndpointUrl,
            @Value("${llm.provider.apiKey:}") String legacyApiKey,
            @Value("${llm.provider.model:gpt-4}") String legacyModelName) {
        this.properties = properties;
        this.legacyEndpointUrl = legacyEndpointUrl;
        this.legacyApiKey = legacyApiKey;
        this.legacyModelName = legacyModelName;
    }

    public List<LlmModelProfile> availableProfiles() {
        List<LlmModelProfile> profiles = new ArrayList<>(properties.getProfiles());
        if (profiles.isEmpty()) {
            profiles.add(LlmModelProfile.legacyDefault(legacyEndpointUrl, legacyApiKey, legacyModelName));
        }
        return profiles.stream()
                .filter(LlmModelProfile::isEnabled)
                .toList();
    }
}
