package com.xbank.harness.orchestration.adapter.in.temporal;

import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.core.config.ConfigurationManager;
import com.xbank.harness.core.harness.AgentHarness;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class AgentHarnessActivitiesImpl implements AgentHarnessActivities {

    private final AgentHarness agentHarness;
    private final ConfigurationManager configurationManager;

    public AgentHarnessActivitiesImpl(AgentHarness agentHarness) {
        this(agentHarness, ConfigurationManager.defaultInstance());
    }

    @Autowired
    public AgentHarnessActivitiesImpl(AgentHarness agentHarness, ConfigurationManager configurationManager) {
        this.agentHarness = Objects.requireNonNull(agentHarness, "AgentHarness cannot be null.");
        this.configurationManager = Objects.requireNonNull(configurationManager, "ConfigurationManager cannot be null.");
    }

    @Override
    public String executeModelDrivenTask(String sessionId, AgentConfiguration config, String taskDescription) {
        return agentHarness.executeTask(sessionId, config, taskDescription);
    }

    @Override
    public AgentConfiguration resolveAgentConfiguration(String agentId, String taskType) {
        return configurationManager.resolveForTask(agentId, taskType);
    }
}
