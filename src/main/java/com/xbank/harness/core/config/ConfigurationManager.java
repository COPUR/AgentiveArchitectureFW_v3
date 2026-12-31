package com.xbank.harness.core.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Loads and validates externalized {@link AgentConfiguration} profiles from YAML / Kubernetes ConfigMaps,
 * keyed by {@code agentId} and {@code taskType} (EAF-US-017 / XBF-20).
 */
@Component
public class ConfigurationManager {

    private static volatile ConfigurationManager defaultInstance;

    private final String defaultAgentId;
    private final String defaultTaskType;
    private final Map<String, Map<String, AgentConfiguration>> profilesByAgentAndTask;

    public ConfigurationManager() {
        this(loadClasspathProperties());
    }

    @Autowired
    public ConfigurationManager(AgentConfigurationProperties properties) {
        AgentConfigurationProperties effective = (properties == null || properties.getProfiles().isEmpty())
                ? loadClasspathProperties()
                : properties;
        this.defaultAgentId = requireNonBlank(effective.getDefaultAgentId(), "agents.default-agent-id cannot be blank.");
        this.defaultTaskType = requireNonBlank(effective.getDefaultTaskType(), "agents.default-task-type cannot be blank.");
        this.profilesByAgentAndTask = buildAndValidate(effective.getProfiles());
    }

    public static ConfigurationManager defaultInstance() {
        ConfigurationManager inst = defaultInstance;
        if (inst == null) {
            inst = new ConfigurationManager();
            defaultInstance = inst;
        }
        return inst;
    }

    public static ConfigurationManager fromYamlFile(Path yamlPath) throws IOException {
        Objects.requireNonNull(yamlPath, "yamlPath cannot be null.");
        String content = Files.readString(yamlPath, StandardCharsets.UTF_8);
        return new ConfigurationManager(parseYamlProperties(content));
    }

    /**
     * Resolves an {@link AgentConfiguration} keyed by {@code agentId} and {@code taskType}, failing closed
     * when either key is missing or unknown.
     */
    public AgentConfiguration getConfiguration(String agentId, String taskType) {
        String resolvedAgent = requireNonBlank(agentId, "Agent ID cannot be blank.");
        String resolvedTask = (taskType == null || taskType.isBlank()) ? defaultTaskType : taskType.trim();

        Map<String, AgentConfiguration> taskMap = profilesByAgentAndTask.get(resolvedAgent);
        if (taskMap == null) {
            throw new IllegalArgumentException("Unknown agent ID in externalized configuration: " + resolvedAgent);
        }
        AgentConfiguration template = taskMap.get(resolvedTask);
        if (template == null) {
            throw new IllegalArgumentException(
                    "Unknown task type '" + resolvedTask + "' for agent ID '" + resolvedAgent + "'");
        }
        return defensiveCopy(resolvedAgent, template);
    }

    /**
     * Resolves configuration for a Temporal task, applying configured defaults when task metadata omits
     * {@code agentId} or {@code taskType}.
     */
    public AgentConfiguration resolveForTask(String agentId, String taskType) {
        String resolvedAgent = (agentId == null || agentId.isBlank()) ? defaultAgentId : agentId.trim();
        String resolvedTask = (taskType == null || taskType.isBlank()) ? defaultTaskType : taskType.trim();
        return getConfiguration(resolvedAgent, resolvedTask);
    }

    /**
     * Backward-compatible single-argument lookup returning the explicit agent's default task profile,
     * or cloning the configured default agent profile stamped with {@code agentId}.
     */
    public AgentConfiguration getConfiguration(String agentId) {
        String resolvedAgent = requireNonBlank(agentId, "Agent ID cannot be blank.");
        Map<String, AgentConfiguration> direct = profilesByAgentAndTask.get(resolvedAgent);
        if (direct != null && direct.containsKey(defaultTaskType)) {
            return defensiveCopy(resolvedAgent, direct.get(defaultTaskType));
        }
        AgentConfiguration fallback = getConfiguration(defaultAgentId, defaultTaskType);
        return defensiveCopy(resolvedAgent, fallback);
    }

    private static AgentConfiguration defensiveCopy(String agentId, AgentConfiguration source) {
        return new AgentConfiguration(
                agentId,
                source.getSystemPrompt(),
                new ArrayList<>(source.getEnabledTools()),
                new ArrayList<>(source.getPermissions())
        );
    }

    private static Map<String, Map<String, AgentConfiguration>> buildAndValidate(
            Map<String, Map<String, AgentConfigurationProperties.TaskAgentProfile>> rawProfiles
    ) {
        if (rawProfiles == null || rawProfiles.isEmpty()) {
            throw new IllegalArgumentException("Externalized agents.profiles configuration must not be empty.");
        }
        Map<String, Map<String, AgentConfiguration>> validated = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, AgentConfigurationProperties.TaskAgentProfile>> agentEntry : rawProfiles.entrySet()) {
            String agentId = requireNonBlank(agentEntry.getKey(), "Agent profile key cannot be blank.");
            Map<String, AgentConfigurationProperties.TaskAgentProfile> tasks = agentEntry.getValue();
            if (tasks == null || tasks.isEmpty()) {
                throw new IllegalArgumentException("Agent '" + agentId + "' must define at least one task type profile.");
            }
            Map<String, AgentConfiguration> taskMap = new LinkedHashMap<>();
            for (Map.Entry<String, AgentConfigurationProperties.TaskAgentProfile> taskEntry : tasks.entrySet()) {
                String taskType = requireNonBlank(taskEntry.getKey(), "Task type key cannot be blank for agent " + agentId);
                AgentConfigurationProperties.TaskAgentProfile profile = taskEntry.getValue();
                if (profile == null) {
                    throw new IllegalArgumentException("Null profile for agent '" + agentId + "' task '" + taskType + "'");
                }
                String prompt = requireNonBlank(
                        profile.getSystemPrompt(),
                        "System prompt cannot be blank for agent '" + agentId + "' task '" + taskType + "'");
                List<String> tools = profile.getEnabledTools() == null ? List.of() : List.copyOf(profile.getEnabledTools());
                List<String> perms = profile.getPermissions() == null ? List.of() : List.copyOf(profile.getPermissions());
                taskMap.put(taskType, new AgentConfiguration(agentId, prompt, tools, perms));
            }
            validated.put(agentId, Map.copyOf(taskMap));
        }
        return Map.copyOf(validated);
    }

    private static AgentConfigurationProperties loadClasspathProperties() {
        try (InputStream is = ConfigurationManager.class.getClassLoader().getResourceAsStream("application.yml")) {
            if (is == null) {
                throw new IllegalStateException("Classpath application.yml not found for externalized agent configuration.");
            }
            String yaml = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return parseYamlProperties(yaml);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read application.yml for agent configuration", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static AgentConfigurationProperties parseYamlProperties(String yamlContent) {
        Yaml yaml = new Yaml();
        Map<String, Object> agentsSection = null;
        for (Object doc : yaml.loadAll(yamlContent)) {
            if (doc instanceof Map<?, ?> root && root.get("agents") instanceof Map<?, ?> agentsMap) {
                agentsSection = (Map<String, Object>) agentsMap;
                break;
            }
        }
        if (agentsSection == null) {
            throw new IllegalArgumentException("YAML configuration missing required 'agents' section.");
        }

        AgentConfigurationProperties props = new AgentConfigurationProperties();
        Object defAgent = agentsSection.get("default-agent-id");
        if (defAgent instanceof String s && !s.isBlank()) {
            props.setDefaultAgentId(stripPlaceholder(s, "open-finance-agent-1"));
        }
        Object defTask = agentsSection.get("default-task-type");
        if (defTask instanceof String s && !s.isBlank()) {
            props.setDefaultTaskType(stripPlaceholder(s, "default"));
        }

        Object rawProfiles = agentsSection.get("profiles");
        if (!(rawProfiles instanceof Map<?, ?> profilesMap) || profilesMap.isEmpty()) {
            throw new IllegalArgumentException("YAML configuration missing non-empty 'agents.profiles' mapping.");
        }

        Map<String, Map<String, AgentConfigurationProperties.TaskAgentProfile>> parsed = new LinkedHashMap<>();
        for (Map.Entry<?, ?> agentEntry : profilesMap.entrySet()) {
            String agentKey = String.valueOf(agentEntry.getKey());
            if (!(agentEntry.getValue() instanceof Map<?, ?> taskEntries)) {
                throw new IllegalArgumentException("Expected task-type mapping under agents.profiles." + agentKey);
            }
            Map<String, AgentConfigurationProperties.TaskAgentProfile> parsedTasks = new LinkedHashMap<>();
            for (Map.Entry<?, ?> taskEntry : taskEntries.entrySet()) {
                String taskKey = String.valueOf(taskEntry.getKey());
                if (!(taskEntry.getValue() instanceof Map<?, ?> fields)) {
                    throw new IllegalArgumentException("Expected profile object under " + agentKey + "." + taskKey);
                }
                AgentConfigurationProperties.TaskAgentProfile profile = new AgentConfigurationProperties.TaskAgentProfile();
                Object sp = fields.get("system-prompt") != null ? fields.get("system-prompt") : fields.get("systemPrompt");
                profile.setSystemPrompt(sp == null ? null : String.valueOf(sp));
                Object et = fields.get("enabled-tools") != null ? fields.get("enabled-tools") : fields.get("enabledTools");
                profile.setEnabledTools(toStringList(et));
                profile.setPermissions(toStringList(fields.get("permissions")));
                parsedTasks.put(taskKey, profile);
            }
            parsed.put(agentKey, parsedTasks);
        }
        props.setProfiles(parsed);
        return props;
    }

    private static List<String> toStringList(Object raw) {
        if (!(raw instanceof List<?> list)) {
            return List.of();
        }
        return list.stream().filter(Objects::nonNull).map(String::valueOf).toList();
    }

    private static String stripPlaceholder(String raw, String fallback) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("${") && trimmed.endsWith("}")) {
            int colon = trimmed.indexOf(':');
            if (colon > 0 && colon < trimmed.length() - 1) {
                return trimmed.substring(colon + 1, trimmed.length() - 1).trim();
            }
            return fallback;
        }
        return trimmed;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
