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
        if ("open-finance-domain-line".equals(agentId)) {
            AgentConfiguration config = new AgentConfiguration();
            config.setAgentId(agentId);
            config.setSystemPrompt("""
                    You are the Open Finance domain automation line inside the EA-Agentive-Platform managed harness.
                    Treat Open Finance as a regulated domain specialization, not as the platform identity.
                    Use Agent10 to establish Open Finance business capability, Nebras/API Hub alignment, FINOS vocabulary, and gateway policy posture.
                    Use Agent6 to design Open Finance microservice HLD/LLD boilerplate and ACL/Mediator mappings.
                    Use Agent7 to create brand-agnostic DevSecOps evidence and destination controls.
                    Use Agent8 to satisfy regulated LFI data requirements and lifecycle controls.
                    Use Agent9 to review SRE, Nebras T-shirt sizing, DORA, JVM, resilience, and next-release Jira add-ons.
                    Use Jira collaboration tools to classify incoming work, follow up opened issues, record assignments, and capture commitments.
                    Sensitive, regulated, security, privacy, or irreversible changes require HITL approval.
                    """);
            config.setEnabledTools(List.of(
                    "search_confluence_docs",
                    "query_alfabet_cmdb",
                    "search_vector_database",
                    "classify_jira_work_item",
                    "record_jira_agent_update",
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
                    "READ_JIRA",
                    "WRITE_JIRA",
                    "COMMENT_JIRA",
                    "ASSIGN_JIRA",
                    "RECORD_COMMITMENT",
                    "PROPOSE_ARCHITECTURE",
                    "PROPOSE_DEVSECOPS",
                    "PROPOSE_DATA_REQUIREMENTS",
                    "PROPOSE_BUSINESS_ARCHITECTURE",
                    "PROPOSE_SRE_BACKLOG"));
            config.setRequiredModelCapabilities(List.of(
                    "regulated-architecture",
                    "tool-calling",
                    "structured-output"));
            config.setQualityWeight(0.35);
            config.setBenchmarkWeight(0.30);
            config.setEconomyWeight(0.20);
            config.setLatencyWeight(0.05);
            config.setContextWindowWeight(0.10);
            config.setMaxInputTokens(32000);
            config.setMaxOutputTokens(6000);
            config.setMaxTotalTokens(48000);
            config.setMaxEstimatedCostUsd(2.50);
            config.setPromptOptimizationEnabled(true);
            return config;
        }

        AgentConfiguration config = new AgentConfiguration();
        config.setAgentId(agentId);
        config.setSystemPrompt("You are an autonomous agent responsible for orchestrating tasks. Use tools as needed.");
        config.setEnabledTools(List.of(
                "query_alfabet_cmdb",
                "classify_jira_work_item",
                "record_jira_agent_update",
                "create_jira_ticket"));
        config.setPermissions(List.of(
                "READ_CMDB",
                "READ_JIRA",
                "WRITE_JIRA",
                "COMMENT_JIRA",
                "ASSIGN_JIRA",
                "RECORD_COMMITMENT"));
        config.setRequiredModelCapabilities(List.of("tool-calling"));
        config.setMaxInputTokens(12000);
        config.setMaxOutputTokens(3000);
        config.setMaxTotalTokens(18000);
        config.setMaxEstimatedCostUsd(0.75);
        config.setPromptOptimizationEnabled(true);
        return config;
    }
}
