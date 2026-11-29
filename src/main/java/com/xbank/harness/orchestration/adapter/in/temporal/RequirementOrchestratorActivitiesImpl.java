package com.xbank.harness.orchestration.adapter.in.temporal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xbank.harness.core.harness.LlmProvider;
import com.xbank.harness.orchestration.application.port.in.TaskDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class RequirementOrchestratorActivitiesImpl implements RequirementOrchestratorActivities {

    private final LlmProvider llmProvider;
    private final ObjectMapper objectMapper;

    @Autowired
    public RequirementOrchestratorActivitiesImpl(LlmProvider llmProvider) {
        this(llmProvider, new ObjectMapper());
    }

    public RequirementOrchestratorActivitiesImpl(LlmProvider llmProvider, ObjectMapper objectMapper) {
        this.llmProvider = llmProvider;
        this.objectMapper = objectMapper;
    }

    @Override
    public String translateToTasks(String rawRequirements) {
        String systemPrompt = "You are a technical orchestrator. Extract technical tasks from the provided Product Requirements Document (PRD). " +
                "You MUST return the output strictly as a JSON array of objects. Each object must have a 'taskId' (string), " +
                "'description' (string detailing the technical need), and 'status' (string, set to 'PENDING'). " +
                "Do not return any markdown formatting or surrounding text, just the raw JSON array.";

        LlmProvider.ModelResponse response = llmProvider.invoke(systemPrompt, rawRequirements, Collections.emptyList());

        if (response == null || response.isToolCall || response.textContent == null || response.textContent.isBlank()) {
            throw new IllegalArgumentException(
                    "Failed to translate requirements to JSON tasks: model did not return a non-empty text payload.");
        }

        List<TaskDTO> validatedTasks = parseAndValidateTasks(response.textContent.trim());
        try {
            return objectMapper.writeValueAsString(validatedTasks);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize validated TaskDTO array.", e);
        }
    }

    private List<TaskDTO> parseAndValidateTasks(String rawJson) {
        JsonNode root;
        try {
            root = objectMapper.readTree(rawJson);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(
                    "Invalid PRD task payload: expected a valid JSON array of TaskDTO objects.", e);
        }

        if (root == null || !root.isArray()) {
            throw new IllegalArgumentException(
                    "Invalid PRD task payload: root JSON element must be an array of TaskDTO objects.");
        }

        List<TaskDTO> tasks;
        try {
            tasks = objectMapper.convertValue(root, new TypeReference<List<TaskDTO>>() {});
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid PRD task payload: unable to bind JSON array elements to TaskDTO.", e);
        }

        if (tasks == null || tasks.isEmpty()) {
            throw new IllegalArgumentException(
                    "Invalid PRD task payload: task array must contain at least one TaskDTO.");
        }

        for (int i = 0; i < tasks.size(); i++) {
            TaskDTO task = tasks.get(i);
            if (task == null) {
                throw new IllegalArgumentException("Invalid PRD task payload: element at index " + i + " is null.");
            }
            if (task.getTaskId() == null || task.getTaskId().isBlank()) {
                throw new IllegalArgumentException(
                        "Invalid PRD task payload: element at index " + i + " is missing a non-blank 'taskId'.");
            }
            if (task.getDescription() == null || task.getDescription().isBlank()) {
                throw new IllegalArgumentException(
                        "Invalid PRD task payload: element at index " + i + " is missing a non-blank 'description'.");
            }
            if (task.getStatus() == null || task.getStatus().isBlank()) {
                task.setStatus("PENDING");
            }
        }

        return tasks;
    }
}
