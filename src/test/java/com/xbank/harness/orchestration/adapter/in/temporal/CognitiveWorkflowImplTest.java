package com.xbank.harness.orchestration.adapter.in.temporal;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CognitiveWorkflowImplTest {

    private static final String TEST_TASK_QUEUE = "CognitiveWorkflowTestQueue";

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
    void terminatesImmediatelyWhenJsonPayloadIsInvalid() {
        Worker worker = testEnv.newWorker(TEST_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(CognitiveWorkflowImpl.class);
        worker.registerActivitiesImplementations(new StubActivities("PASS", new CountDownLatch(0)));
        testEnv.start();

        CognitiveWorkflow workflow = testEnv.getWorkflowClient().newWorkflowStub(
                CognitiveWorkflow.class,
                WorkflowOptions.newBuilder().setTaskQueue(TEST_TASK_QUEUE).setWorkflowId("cog-invalid-json").build());

        String result = workflow.executeSdclCycle("{not-a-json-array");

        assertEquals("Workflow Terminated: Invalid JSON payload provided for tasks.", result);
    }

    @Test
    void skipsCabAndCompletesNextTasksWhenComplianceReturnsHardStop() {
        Worker worker = testEnv.newWorker(TEST_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(CognitiveWorkflowImpl.class);
        worker.registerActivitiesImplementations(new StubActivities("HARD_STOP: PUBLIC_S3_BUCKET", new CountDownLatch(0)));
        testEnv.start();

        CognitiveWorkflow workflow = testEnv.getWorkflowClient().newWorkflowStub(
                CognitiveWorkflow.class,
                WorkflowOptions.newBuilder().setTaskQueue(TEST_TASK_QUEUE).setWorkflowId("cog-hard-stop").build());

        String report = workflow.executeSdclCycle("[{\"taskId\":\"T-10\",\"description\":\"Expose bucket\"}]");

        assertTrue(report.contains("Executing Task: T-10"));
        assertTrue(report.contains("Failed at Agent 3 (Compliance): HARD_STOP: PUBLIC_S3_BUCKET"));
    }

    @Test
    void recordsGovernanceRejectionWhenCabRejectsSignal() throws Exception {
        CountDownLatch cabNotified = new CountDownLatch(1);
        Worker worker = testEnv.newWorker(TEST_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(CognitiveWorkflowImpl.class);
        worker.registerActivitiesImplementations(new StubActivities("PASS_COMPLIANCE", cabNotified));
        testEnv.start();

        CognitiveWorkflow workflow = testEnv.getWorkflowClient().newWorkflowStub(
                CognitiveWorkflow.class,
                WorkflowOptions.newBuilder().setTaskQueue(TEST_TASK_QUEUE).setWorkflowId("cog-cab-reject").build());

        WorkflowClient.start(workflow::executeSdclCycle, "[{\"taskId\":\"T-20\",\"description\":\"Update payment route\"}]");
        assertTrue(cabNotified.await(10, TimeUnit.SECONDS), "CAB notification should occur before voting");

        workflow.approveCab(false);
        String report = WorkflowStub.fromTyped(workflow).getResult(String.class);

        assertTrue(report.contains("Executing Task: T-20"));
        assertTrue(report.contains("Failed at Agent 4 (Governance): CAB Rejected"));
    }

    @Test
    void computesDoraMetricsWhenCabApprovesSignal() throws Exception {
        CountDownLatch cabNotified = new CountDownLatch(1);
        Worker worker = testEnv.newWorker(TEST_TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(CognitiveWorkflowImpl.class);
        worker.registerActivitiesImplementations(new StubActivities("PASS_COMPLIANCE", cabNotified));
        testEnv.start();

        CognitiveWorkflow workflow = testEnv.getWorkflowClient().newWorkflowStub(
                CognitiveWorkflow.class,
                WorkflowOptions.newBuilder().setTaskQueue(TEST_TASK_QUEUE).setWorkflowId("cog-cab-approve").build());

        WorkflowClient.start(workflow::executeSdclCycle, "[{\"taskId\":\"T-30\",\"description\":\"Deploy balance endpoint\"}]");
        assertTrue(cabNotified.await(10, TimeUnit.SECONDS), "CAB notification should occur before voting");

        workflow.approveCab(true);
        String report = WorkflowStub.fromTyped(workflow).getResult(String.class);

        assertTrue(report.contains("Executing Task: T-30"));
        assertTrue(report.contains("Success. DORA: DORA_OK:DEPLOY-T-30"));
    }

    private static final class StubActivities implements OrchestrationActivities {
        private final String complianceOutcome;
        private final CountDownLatch cabNotified;

        private StubActivities(String complianceOutcome, CountDownLatch cabNotified) {
            this.complianceOutcome = complianceOutcome;
            this.cabNotified = cabNotified;
        }

        @Override
        public String ingestAndMap(String prdContent) {
            return "BIAN_PAYMENT_EXECUTION";
        }

        @Override
        public String queryTopology(String mappedDomain) {
            return "LLD_SCHEMA_" + mappedDomain;
        }

        @Override
        public String runComplianceGate(String lldSchema) {
            return complianceOutcome;
        }

        @Override
        public void notifyCabBoard(String complianceResult) {
            cabNotified.countDown();
        }

        @Override
        public String computeDoraMetrics(String deploymentId) {
            return "DORA_OK:" + deploymentId;
        }
    }
}
