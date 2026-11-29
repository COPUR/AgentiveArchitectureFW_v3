package com.xbank.harness.orchestration.adapter.in.temporal;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xbank.harness.core.harness.LlmProvider;
import com.xbank.harness.orchestration.application.port.in.TaskDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequirementOrchestratorActivitiesImplTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void acceptsValidNonEmptyTaskDtoJsonArray() throws Exception {
        LlmProvider provider = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false,
                null,
                null,
                "[{\"taskId\":\"T-101\",\"description\":\"Expose FAPI2 account balance endpoint\",\"status\":\"PENDING\"}]");
        RequirementOrchestratorActivitiesImpl activities = new RequirementOrchestratorActivitiesImpl(provider);

        String json = activities.translateToTasks("PRD: Open Finance Balance API");
        List<TaskDTO> tasks = objectMapper.readValue(json, new TypeReference<>() {});

        assertEquals(1, tasks.size());
        assertEquals("T-101", tasks.getFirst().getTaskId());
        assertEquals("Expose FAPI2 account balance endpoint", tasks.getFirst().getDescription());
        assertEquals("PENDING", tasks.getFirst().getStatus());
    }

    @Test
    void rejectsEmptyJsonArray() {
        LlmProvider provider = (sys, user, tools) -> new LlmProvider.ModelResponse(false, null, null, "[]");
        RequirementOrchestratorActivitiesImpl activities = new RequirementOrchestratorActivitiesImpl(provider);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> activities.translateToTasks("PRD: empty"));
        assertTrue(ex.getMessage().contains("at least one TaskDTO"));
    }

    @Test
    void rejectsMalformedOrNonArrayJson() {
        LlmProvider malformedProvider = (sys, user, tools) ->
                new LlmProvider.ModelResponse(false, null, null, "not valid json");
        LlmProvider objectProvider = (sys, user, tools) ->
                new LlmProvider.ModelResponse(false, null, null, "{\"taskId\":\"T-1\",\"description\":\"desc\"}");

        assertThrows(IllegalArgumentException.class,
                () -> new RequirementOrchestratorActivitiesImpl(malformedProvider).translateToTasks("PRD"));
        assertThrows(IllegalArgumentException.class,
                () -> new RequirementOrchestratorActivitiesImpl(objectProvider).translateToTasks("PRD"));
    }

    @Test
    void rejectsTasksWithBlankTaskIdOrDescription() {
        LlmProvider missingTaskId = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false, null, null, "[{\"taskId\":\"   \",\"description\":\"Valid description\"}]");
        LlmProvider missingDescription = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false, null, null, "[{\"taskId\":\"T-2\",\"description\":\"\"}]");

        IllegalArgumentException idEx = assertThrows(IllegalArgumentException.class,
                () -> new RequirementOrchestratorActivitiesImpl(missingTaskId).translateToTasks("PRD"));
        IllegalArgumentException descEx = assertThrows(IllegalArgumentException.class,
                () -> new RequirementOrchestratorActivitiesImpl(missingDescription).translateToTasks("PRD"));

        assertTrue(idEx.getMessage().contains("taskId"));
        assertTrue(descEx.getMessage().contains("description"));
    }

    @Test
    void rejectsToolCallOrEmptyModelResponses() {
        LlmProvider toolCallProvider = (sys, user, tools) ->
                new LlmProvider.ModelResponse(true, "jira", objectMapper.createObjectNode(), null);
        LlmProvider emptyProvider = (sys, user, tools) ->
                new LlmProvider.ModelResponse(false, null, null, "   ");

        assertThrows(IllegalArgumentException.class,
                () -> new RequirementOrchestratorActivitiesImpl(toolCallProvider).translateToTasks("PRD"));
        assertThrows(IllegalArgumentException.class,
                () -> new RequirementOrchestratorActivitiesImpl(emptyProvider).translateToTasks("PRD"));
    }
}
