package com.xbank.harness.orchestration.adapter.in.temporal;

import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.core.harness.AgentHarness;
import com.xbank.harness.core.harness.LlmProvider;
import com.xbank.harness.core.memory.PersistentMemoryManager;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenFinanceWorkflowImplTest {

    private static final String TEST_TASK_QUEUE = "OpenFinanceTestQueue";

    private TestWorkflowEnvironment testEnv;

    @BeforeEach
    void setUp() {
        testEnv = TestWorkflowEnvironment.newInstance();
    }

    @AfterEach
    void tearDown() {
        if (testEnv != null) {
            testEnv.close();
        }
    }

    @Test
    void executesTasksAndCompletesWhenCabApprovesSignal() throws Exception {
        CountDownLatch harnessExecuted = new CountDownLatch(1);
        List<String> observedSessions = Collections.synchronizedList(new ArrayList<>());

        LlmProvider prdLlm = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false,
                null,
                null,
                "[{\"taskId\":\"T-CAB-1\",\"description\":\"Provision Open Finance balance route\",\"status\":\"PENDING\"}]");
        LlmProvider harnessLlm = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false,
                null,
                null,
                "JIRA_TICKET_CREATED: COR-901 ready for CAB approval");

        Path tempMemDir = Files.createTempDirectory("xbank-temporal-approve-");
        AgentHarness realHarness = new AgentHarness(
                harnessLlm,
                Collections.emptyList(),
                Collections.emptyList(),
                new PersistentMemoryManager(tempMemDir));

        AgentHarnessActivitiesImpl realHarnessActivities = new AgentHarnessActivitiesImpl(realHarness);
        AgentHarnessActivities instrumentedHarnessActivities = new AgentHarnessActivities() {
            @Override
            public String executeModelDrivenTask(String sessionId, AgentConfiguration config, String taskDescription) {
                observedSessions.add(sessionId);
                String result = realHarnessActivities.executeModelDrivenTask(sessionId, config, taskDescription);
                harnessExecuted.countDown();
                return result;
            }
        };

        Worker worker = testEnv.newWorker(TEST_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(OpenFinanceWorkflowImpl.class);
        worker.registerActivitiesImplementations(
                new RequirementOrchestratorActivitiesImpl(prdLlm),
                instrumentedHarnessActivities);
        testEnv.start();

        WorkflowClient client = testEnv.getWorkflowClient();
        OpenFinanceWorkflow workflow = client.newWorkflowStub(
                OpenFinanceWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(TEST_TASK_QUEUE)
                        .setWorkflowId("wf-cab-approve-1")
                        .build());

        WorkflowClient.start(workflow::executeOpenFinanceCycle, "PRD: Open Finance Account Balance");
        assertTrue(harnessExecuted.await(10, TimeUnit.SECONDS), "AgentHarness activity should execute before CAB signal");

        workflow.approveCab(true);
        String report = WorkflowStub.fromTyped(workflow).getResult(String.class);

        assertTrue(report.contains("Executing Task: T-CAB-1"));
        assertTrue(report.contains("JIRA_TICKET_CREATED: COR-901"));
        assertFalse(report.contains("Rejected by CAB."));
        assertEquals(List.of("wf-cab-approve-1-T-CAB-1"), observedSessions);
    }

    @Test
    void recordsCabRejectionWhenApproveCabFalseSignalReceived() throws Exception {
        CountDownLatch harnessExecuted = new CountDownLatch(1);

        LlmProvider prdLlm = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false,
                null,
                null,
                "[{\"taskId\":\"T-CAB-2\",\"description\":\"Deploy CDE card authorization endpoint\",\"status\":\"PENDING\"}]");
        AgentHarnessActivities harnessActivities = (sessionId, config, taskDescription) -> {
            harnessExecuted.countDown();
            return "JIRA_TICKET_CREATED: COR-902 awaiting CAB vote";
        };

        Worker worker = testEnv.newWorker(TEST_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(OpenFinanceWorkflowImpl.class);
        worker.registerActivitiesImplementations(
                new RequirementOrchestratorActivitiesImpl(prdLlm),
                harnessActivities);
        testEnv.start();

        WorkflowClient client = testEnv.getWorkflowClient();
        OpenFinanceWorkflow workflow = client.newWorkflowStub(
                OpenFinanceWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(TEST_TASK_QUEUE)
                        .setWorkflowId("wf-cab-reject-1")
                        .build());

        WorkflowClient.start(workflow::executeOpenFinanceCycle, "PRD: Card Authorization CDE");
        assertTrue(harnessExecuted.await(10, TimeUnit.SECONDS), "AgentHarness activity should execute before CAB signal");

        workflow.approveCab(false);
        String report = WorkflowStub.fromTyped(workflow).getResult(String.class);

        assertTrue(report.contains("Executing Task: T-CAB-2"));
        assertTrue(report.contains("Task T-CAB-2 Rejected by CAB."));
    }

    @Test
    void executesMultiTaskPrdWithIsolatedSessionIdsWithoutCabPause() {
        List<String> observedSessions = Collections.synchronizedList(new ArrayList<>());

        LlmProvider prdLlm = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false,
                null,
                null,
                "[{\"taskId\":\"T-1\",\"description\":\"Analyze BIAN Account domain\",\"status\":\"PENDING\"},"
                        + "{\"taskId\":\"T-2\",\"description\":\"Verify PCI-DSS token schema\",\"status\":\"PENDING\"}]");
        AgentHarnessActivities harnessActivities = (sessionId, config, taskDescription) -> {
            observedSessions.add(sessionId);
            return "COMPLETED_ANALYSIS: " + taskDescription;
        };

        Worker worker = testEnv.newWorker(TEST_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(OpenFinanceWorkflowImpl.class);
        worker.registerActivitiesImplementations(
                new RequirementOrchestratorActivitiesImpl(prdLlm),
                harnessActivities);
        testEnv.start();

        WorkflowClient client = testEnv.getWorkflowClient();
        OpenFinanceWorkflow workflow = client.newWorkflowStub(
                OpenFinanceWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(TEST_TASK_QUEUE)
                        .setWorkflowId("wf-multi-1")
                        .build());

        String report = workflow.executeOpenFinanceCycle("PRD: Multi-domain analysis");

        assertTrue(report.contains("Executing Task: T-1"));
        assertTrue(report.contains("Executing Task: T-2"));
        assertEquals(List.of("wf-multi-1-T-1", "wf-multi-1-T-2"), observedSessions);
    }
}
