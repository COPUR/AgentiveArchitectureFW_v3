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
