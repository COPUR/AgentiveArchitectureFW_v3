package com.xbank.harness.core.harness;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "llm.model-catalog")
public class ModelCatalogProperties {

    private List<LlmModelProfile> profiles = new ArrayList<>();

    public List<LlmModelProfile> getProfiles() {
        return profiles == null ? List.of() : profiles;
    }

    public void setProfiles(List<LlmModelProfile> profiles) {
        this.profiles = profiles == null ? new ArrayList<>() : new ArrayList<>(profiles);
    }
}
