package com.xbank.harness.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Externalized Spring Boot {@code agents.*} properties loaded from YAML and Kubernetes ConfigMaps,
 * keyed by {@code agentId -> taskType}.
 */
@Component
@ConfigurationProperties(prefix = "agents")
public class AgentConfigurationProperties {

    private String defaultAgentId = "open-finance-agent-1";
    private String defaultTaskType = "default";
    private Map<String, Map<String, TaskAgentProfile>> profiles = new LinkedHashMap<>();

    public String getDefaultAgentId() {
        return defaultAgentId;
    }

    public void setDefaultAgentId(String defaultAgentId) {
        this.defaultAgentId = defaultAgentId;
    }

    public String getDefaultTaskType() {
        return defaultTaskType;
    }

    public void setDefaultTaskType(String defaultTaskType) {
        this.defaultTaskType = defaultTaskType;
    }

    public Map<String, Map<String, TaskAgentProfile>> getProfiles() {
        return profiles;
    }

    public void setProfiles(Map<String, Map<String, TaskAgentProfile>> profiles) {
        this.profiles = profiles == null ? new LinkedHashMap<>() : new LinkedHashMap<>(profiles);
    }

    public static class TaskAgentProfile {
        private String systemPrompt;
        private List<String> enabledTools = new ArrayList<>();
        private List<String> permissions = new ArrayList<>();

        public String getSystemPrompt() {
            return systemPrompt;
        }

        public void setSystemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
        }

        public List<String> getEnabledTools() {
            return enabledTools;
        }

        public void setEnabledTools(List<String> enabledTools) {
            this.enabledTools = enabledTools == null ? new ArrayList<>() : new ArrayList<>(enabledTools);
        }

        public List<String> getPermissions() {
            return permissions;
        }

        public void setPermissions(List<String> permissions) {
            this.permissions = permissions == null ? new ArrayList<>() : new ArrayList<>(permissions);
        }
    }
}
