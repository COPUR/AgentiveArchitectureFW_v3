package com.xbank.harness.orchestration.adapter.in.temporal;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xbank.harness.orchestration.application.port.in.TaskDTO;
import com.xbank.harness.observability.EpochTimestamp;
import com.xbank.harness.observability.W3cTraceContext;
import io.temporal.workflow.Workflow;
import io.temporal.activity.ActivityOptions;

import java.time.Duration;
import java.util.List;

public class ManagedHarnessWorkflowImpl implements ManagedHarnessWorkflow {

    private boolean isCabApproved = false;
    private boolean cabVoteReceived = false;

    private final RequirementOrchestratorActivities reqActivities = Workflow.newActivityStub(
            RequirementOrchestratorActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofMinutes(5))
                    .build());

    private final AgentHarnessActivities harnessActivities = Workflow.newActivityStub(
            AgentHarnessActivities.class,
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofMinutes(30))
                    .build());

    @Override
    public String executeManagedHarnessCycle(String rawRequirements, String traceparent, String tracestate) {
        W3cTraceContext workflowTraceContext = W3cTraceContext.fromOrCreate(traceparent, tracestate);

        // 1. Translate Raw Requirements to Structured Tasks
        var jsonTasksPayload = reqActivities.translateToTasks(rawRequirements);
        
        var mapper = new ObjectMapper();
        List<TaskDTO> tasks;
        try {
            tasks = mapper.readValue(jsonTasksPayload, new TypeReference<List<TaskDTO>>() {});
        } catch (Exception e) {
            return "Workflow Terminated: Invalid JSON payload generated for tasks.";
        }

        var finalReport = new StringBuilder("EA-Agentive-Platform Managed Harness Workflow Execution Report:\n");
        
        // 2. Iterative Looping with Isolated State (Ralph Architecture + Model-Driven Harness)
        for (var task : tasks) {
            finalReport.append("Executing Task: ").append(task.getTaskId()).append("\n");
            
            // Generate a session ID for memory scoping
            var sessionId = Workflow.getInfo().getWorkflowId() + "-" + task.getTaskId();
            
            // Hot-Swappable Logic: Config defined at API level (mocked here for demonstration)
            var config = new com.xbank.harness.core.config.AgentConfiguration();
            config.setAgentId("open-finance-domain-line");
            config.setSystemPrompt("""
                    You are the Open Finance domain automation line inside the EA-Agentive-Platform managed harness.
                    Treat Open Finance as a regulated domain specialization, not as the platform identity.
                    Close the gap between the Agent-FTE harness and the ACL/Mediator layer.
                    Sequence Agent10 business architecture, Agent6 Open Finance architecture, Agent7 DevSecOps, Agent8 data architecture, and Agent9 SRE review.
                    Use Jira collaboration tools to classify work items, follow up existing issues, record assignments, and capture commitments.
                    Require HITL for regulated LFI, security, privacy, resilience, and irreversible deployment decisions.
                    """);
            config.setEnabledTools(java.util.List.of(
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
            config.setPermissions(java.util.List.of(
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
            config.setContextProfileId(task.getContextProfileId());
            config.setEvidencePackReferences(task.getEvidencePackReferences());
            config.setWorkItemReference(workItemReference(task));
            W3cTraceContext taskTraceContext = workflowTraceContext.nextSpan();
            config.setTraceparent(taskTraceContext.traceparent());
            config.setTracestate(taskTraceContext.tracestate());
            config.setStartedEpochMillis(EpochTimestamp.now().epochMillis());
            config.setMaxInputTokens(32000);
            config.setMaxOutputTokens(6000);
            config.setMaxTotalTokens(48000);
            config.setMaxEstimatedCostUsd(2.50);
            config.setPromptOptimizationEnabled(true);
            
            // Reset state for each isolated task iteration
            isCabApproved = false;
            cabVoteReceived = false;
            
            // Dynamic Sequencing via the Agent Harness with Context
            var taskResult = harnessActivities.executeModelDrivenTask(sessionId, config, taskPrompt(task));
            
            finalReport.append("  -> Harness Result: ").append(taskResult).append("\n");
            
            // Wait for human-in-the-loop if the harness requested it (mocked logic for CAB approval)
            if (taskResult.contains("JIRA_TICKET_CREATED")) {
                Workflow.await(() -> cabVoteReceived);
                if (!isCabApproved) {
                    finalReport.append("  -> Task ").append(task.getTaskId()).append(" Rejected by CAB.\n");
                    continue;
                }
            }
            
            task.setStatus("COMPLETED");
        }

        return finalReport.toString();
    }

    @Override
    public void approveCab(boolean approved) {
        this.isCabApproved = approved;
        this.cabVoteReceived = true;
    }

    private String taskPrompt(TaskDTO task) {
        StringBuilder prompt = new StringBuilder(task.getDescription() == null ? "" : task.getDescription());
        append(prompt, "Jira key", task.getJiraKey());
        append(prompt, "Work item type", task.getWorkItemType());
        append(prompt, "Parent key", task.getParentKey());
        append(prompt, "Assignee", task.getAssignee());
        if (task.getCommitments() != null && !task.getCommitments().isEmpty()) {
            prompt.append("\nCommitments: ").append(String.join("; ", task.getCommitments()));
        }
        return prompt.toString();
    }

    private String workItemReference(TaskDTO task) {
        if (task.getJiraKey() != null && !task.getJiraKey().isBlank()) {
            return task.getJiraKey();
        }
        return task.getTaskId();
    }

    private void append(StringBuilder prompt, String label, String value) {
        if (value != null && !value.isBlank()) {
            prompt.append("\n").append(label).append(": ").append(value);
        }
    }
}
