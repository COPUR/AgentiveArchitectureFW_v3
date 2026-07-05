package com.xbank.harness.orchestration.application.port.in;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class TaskDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String taskId;
    private String description;
    private String status;
    private String relatedPrd;
    private String jiraKey;
    private String workItemType;
    private String parentKey;
    private String assignee;
    private List<String> commitments = new ArrayList<>();
    private String contextProfileId;
    private List<String> evidencePackReferences = new ArrayList<>();

    public TaskDTO() {}

    public TaskDTO(String taskId, String description, String relatedPrd) {
        this.taskId = taskId;
        this.description = description;
        this.relatedPrd = relatedPrd;
        this.status = "PENDING";
    }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRelatedPrd() { return relatedPrd; }
    public void setRelatedPrd(String relatedPrd) { this.relatedPrd = relatedPrd; }

    public String getJiraKey() { return jiraKey; }
    public void setJiraKey(String jiraKey) { this.jiraKey = jiraKey; }

    public String getWorkItemType() { return workItemType; }
    public void setWorkItemType(String workItemType) { this.workItemType = workItemType; }

    public String getParentKey() { return parentKey; }
    public void setParentKey(String parentKey) { this.parentKey = parentKey; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public List<String> getCommitments() {
        return commitments == null ? List.of() : commitments;
    }

    public void setCommitments(List<String> commitments) {
        this.commitments = commitments == null ? new ArrayList<>() : new ArrayList<>(commitments);
    }

    public String getContextProfileId() { return contextProfileId; }
    public void setContextProfileId(String contextProfileId) { this.contextProfileId = contextProfileId; }

    public List<String> getEvidencePackReferences() {
        return evidencePackReferences == null ? List.of() : evidencePackReferences;
    }

    public void setEvidencePackReferences(List<String> evidencePackReferences) {
        this.evidencePackReferences = evidencePackReferences == null
                ? new ArrayList<>()
                : new ArrayList<>(evidencePackReferences);
    }
}
