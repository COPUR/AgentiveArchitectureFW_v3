package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.core.harness.ToolDefinition;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class JiraWorkItemClassifier implements ToolDefinition {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String getName() {
        return "classify_jira_work_item";
    }

    @Override
    public String getDescription() {
        return "Classifies Jira input as project, initiative, epic, story, task, sub-task, bug, spike, risk, tech debt, change, or incident and recommends routing fields.";
    }

    @Override
    public String getInputSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "jiraKey": { "type": "string", "description": "Existing Jira key when available." },
                    "title": { "type": "string", "description": "Jira summary, request title, or task heading." },
                    "description": { "type": "string", "description": "Issue body, PRD text, comment, or task details." },
                    "existingIssueType": { "type": "string", "description": "Jira issue type already supplied by Jira or the user." },
                    "labels": { "type": "array", "items": { "type": "string" } },
                    "parentKey": { "type": "string", "description": "Parent project, initiative, epic, or story key." }
                  },
                  "required": ["title"]
                }
                """;
    }

    @Override
    public String execute(JsonNode input) {
        String title = text(input, "title", "");
        String description = text(input, "description", "");
        String existingIssueType = text(input, "existingIssueType", "");
        JiraWorkItemType type = classify(title, description, existingIssueType);

        ObjectNode output = mapper.createObjectNode();
        output.put("status", "JIRA_WORK_ITEM_CLASSIFIED");
        output.put("jiraKey", text(input, "jiraKey", ""));
        output.put("workItemType", type.name());
        output.put("jiraEntity", type.isProjectContainer() ? "PROJECT_CONTAINER" : "ISSUE");
        output.put("confidence", confidence(type, title, description, existingIssueType));
        output.put("routingReason", routingReason(type));
        output.put("parentKey", text(input, "parentKey", ""));

        ArrayNode requiredFields = output.putArray("requiredFields");
        for (String field : type.requiredFields()) {
            requiredFields.add(field);
        }

        ArrayNode recommendedLabels = output.putArray("recommendedLabels");
        recommendedLabels.add("ea-agentive-platform");
        recommendedLabels.add(type.name().toLowerCase(Locale.ROOT).replace('_', '-'));
        if (type == JiraWorkItemType.BUG || type == JiraWorkItemType.INCIDENT) {
            recommendedLabels.add("triage-required");
        }

        output.put("agentInstruction", "Agents may discuss this item, but external Jira mutation must use record_jira_agent_update with an explicit action and evidence.");
        return output.toPrettyString();
    }

    private JiraWorkItemType classify(String title, String description, String existingIssueType) {
        String supplied = normalize(existingIssueType);
        if (!supplied.isBlank()) {
            JiraWorkItemType parsed = JiraWorkItemType.from(supplied);
            if (parsed != null) {
                return parsed;
            }
        }

        String text = normalize(title + " " + description);
        if (containsAny(text, "incident", "sev1", "sev2", "production outage", "service down", "major incident")) {
            return JiraWorkItemType.INCIDENT;
        }
        if (containsAny(text, "bug", "defect", "error", "failure", "failed", "broken", "regression", "hotfix")) {
            return JiraWorkItemType.BUG;
        }
        if (containsAny(text, "project charter", "project setup", "new project", "program", "workstream", "portfolio")) {
            return JiraWorkItemType.PROJECT;
        }
        if (containsAny(text, "initiative", "investment theme", "strategic objective", "quarterly outcome")) {
            return JiraWorkItemType.INITIATIVE;
        }
        if (containsAny(text, "epic", "capability", "customer journey", "value stream", "domain rollout")) {
            return JiraWorkItemType.EPIC;
        }
        if (containsAny(text, "user story", "as a ", "story acceptance", "acceptance criteria")) {
            return JiraWorkItemType.STORY;
        }
        if (containsAny(text, "sub-task", "subtask", "child task")) {
            return JiraWorkItemType.SUB_TASK;
        }
        if (containsAny(text, "spike", "research", "investigate", "proof of concept", "poc")) {
            return JiraWorkItemType.SPIKE;
        }
        if (containsAny(text, "risk", "threat", "control gap", "audit finding")) {
            return JiraWorkItemType.RISK;
        }
        if (containsAny(text, "tech debt", "technical debt", "refactor", "decommission", "strangler")) {
            return JiraWorkItemType.TECH_DEBT;
        }
        if (containsAny(text, "change request", "cab", "release change", "deployment change")) {
            return JiraWorkItemType.CHANGE;
        }
        return JiraWorkItemType.TASK;
    }

    private String routingReason(JiraWorkItemType type) {
        return switch (type) {
            case PROJECT -> "Treat as a Jira project/container decision; require product, architecture, delivery owner, and governance setup before child issues.";
            case INITIATIVE -> "Treat as portfolio/initiative scope; decompose into epics before engineering tasks.";
            case EPIC -> "Treat as a capability or journey-level backlog item; decompose into stories, tasks, controls, and evidence items.";
            case STORY -> "Treat as user-value delivery with acceptance criteria and product owner validation.";
            case TASK -> "Treat as direct executable work with owner, due date, and definition of done.";
            case SUB_TASK -> "Treat as child execution detail under a parent issue.";
            case BUG -> "Treat as defect triage; require severity, reproduction, impact, owner, and fix validation.";
            case SPIKE -> "Treat as time-boxed research with decision output and follow-up backlog.";
            case RISK -> "Treat as risk/control issue with owner, mitigation, acceptance, and evidence.";
            case TECH_DEBT -> "Treat as refactoring/debt item with impact, migration path, and risk reduction.";
            case CHANGE -> "Treat as governed change requiring CAB/HITL evidence and rollback plan.";
            case INCIDENT -> "Treat as production incident with severity, incident commander, timeline, RCA, and postmortem commitments.";
        };
    }

    private double confidence(JiraWorkItemType type, String title, String description, String existingIssueType) {
        if (existingIssueType != null && !existingIssueType.isBlank()) {
            return 0.95;
        }
        String text = normalize(title + " " + description);
        return switch (type) {
            case TASK -> text.length() < 24 ? 0.55 : 0.68;
            case PROJECT, INITIATIVE, EPIC, BUG, INCIDENT -> 0.86;
            default -> 0.78;
        };
    }

    private boolean containsAny(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }

    private String text(JsonNode input, String field, String fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || value.isNull() ? fallback : value.asText(fallback);
    }

    private enum JiraWorkItemType {
        PROJECT(true, "projectName", "projectLead", "businessOwner", "deliveryOwner", "governanceModel"),
        INITIATIVE(false, "summary", "businessOutcome", "owner", "targetQuarter"),
        EPIC(false, "summary", "capability", "productOwner", "acceptanceCriteria"),
        STORY(false, "summary", "userValue", "acceptanceCriteria", "definitionOfDone"),
        TASK(false, "summary", "owner", "definitionOfDone"),
        SUB_TASK(false, "summary", "parentKey", "owner", "definitionOfDone"),
        BUG(false, "summary", "severity", "stepsToReproduce", "expectedResult", "actualResult"),
        SPIKE(false, "summary", "researchQuestion", "timebox", "decisionOutput"),
        RISK(false, "summary", "riskOwner", "impact", "mitigation", "acceptance"),
        TECH_DEBT(false, "summary", "impact", "targetArchitecture", "migrationPath"),
        CHANGE(false, "summary", "changeWindow", "approver", "rollbackPlan"),
        INCIDENT(false, "summary", "severity", "incidentCommander", "timeline", "rca");

        private final boolean projectContainer;
        private final String[] requiredFields;

        JiraWorkItemType(boolean projectContainer, String... requiredFields) {
            this.projectContainer = projectContainer;
            this.requiredFields = requiredFields;
        }

        static JiraWorkItemType from(String value) {
            String normalized = value.replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
            for (JiraWorkItemType type : values()) {
                if (type.name().equals(normalized)) {
                    return type;
                }
            }
            return null;
        }

        boolean isProjectContainer() {
            return projectContainer;
        }

        String[] requiredFields() {
            return requiredFields;
        }
    }
}
