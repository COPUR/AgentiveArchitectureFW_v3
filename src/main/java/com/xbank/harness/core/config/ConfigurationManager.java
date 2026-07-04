package com.xbank.harness.core.config;

import org.springframework.stereotype.Component;
import java.util.List;

/**
 * Manages the loading and hot-swapping of Agent Configurations.
 */
@Component
public class ConfigurationManager {

    public AgentConfiguration getConfiguration(String agentId, String contextProfileId) {
        AgentConfiguration config = getConfiguration(agentId);
        config.setContextProfileId(contextProfileId);
        return config;
    }

    /**
     * Loads the agent configuration dynamically. In a real scenario, this would load
     * from a YAML/JSON file or a database to enable hot-swapping without redeploy.
     */
    public AgentConfiguration getConfiguration(String agentId) {
        if ("opf-automation-line".equals(agentId)) {
            AgentConfiguration config = new AgentConfiguration();
            config.setAgentId(agentId);
            config.setSystemPrompt("""
                    You are the OPF automation line inside the X_Bank managed harness.
                    Use Agent10 to establish OPF business capability, Nebras/API Hub alignment, FINOS vocabulary, and gateway policy posture.
                    Use Agent6 to design OPF microservice HLD/LLD boilerplate and ACL/Mediator mappings.
                    Use Agent7 to create brand-agnostic DevSecOps evidence and destination controls.
                    Use Agent8 to satisfy regulated LFI data requirements and lifecycle controls.
                    Use Agent9 to review SRE, Nebras T-shirt sizing, DORA, JVM, resilience, and next-release Jira add-ons.
                    Sensitive, regulated, security, privacy, or irreversible changes require HITL approval.
                    """);
            config.setEnabledTools(List.of(
                    "search_confluence_docs",
                    "query_alfabet_cmdb",
                    "search_vector_database",
                    "agent10_business_architect",
                    "agent6_opf_microservice_architect",
                    "agent7_fullstack_devsecops",
                    "agent8_data_architect",
                    "agent9_sre_reviewer",
                    "create_jira_ticket"));
            config.setPermissions(List.of(
                    "READ_CONFLUENCE",
                    "READ_CMDB",
                    "READ_NEBRAS_REPORTS",
                    "WRITE_JIRA",
                    "PROPOSE_ARCHITECTURE",
                    "PROPOSE_DEVSECOPS",
                    "PROPOSE_DATA_REQUIREMENTS",
                    "PROPOSE_BUSINESS_ARCHITECTURE",
                    "PROPOSE_SRE_BACKLOG"));
            return config;
        }

        AgentConfiguration config = new AgentConfiguration();
        config.setAgentId(agentId);
        config.setSystemPrompt("You are an autonomous agent responsible for orchestrating tasks. Use tools as needed.");
        config.setEnabledTools(List.of("query_alfabet_cmdb", "create_jira_ticket"));
        config.setPermissions(List.of("READ_CMDB", "WRITE_JIRA"));
        return config;
    }
}
