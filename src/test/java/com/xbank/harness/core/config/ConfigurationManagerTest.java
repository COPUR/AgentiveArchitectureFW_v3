package com.xbank.harness.core.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationManagerTest {

    @Test
    void loadsDefaultAgentConfigurationAndSupportsConstructorOverload() {
        ConfigurationManager manager = new ConfigurationManager();
        AgentConfiguration loaded = manager.getConfiguration("agent-42");

        assertEquals("agent-42", loaded.getAgentId());
        assertTrue(loaded.getSystemPrompt().contains("autonomous agent"));
        assertEquals(List.of("query_alfabet_cmdb", "create_jira_ticket"), loaded.getEnabledTools());
        assertEquals(List.of("READ_CMDB", "WRITE_JIRA"), loaded.getPermissions());

        AgentConfiguration explicit = new AgentConfiguration(
                "agent-99",
                "Custom prompt",
                List.of("search_vector_database"),
                List.of("READ_RULES"));
        assertEquals("agent-99", explicit.getAgentId());
        assertEquals("Custom prompt", explicit.getSystemPrompt());
        assertEquals(List.of("search_vector_database"), explicit.getEnabledTools());
        assertEquals(List.of("READ_RULES"), explicit.getPermissions());
    }
}
