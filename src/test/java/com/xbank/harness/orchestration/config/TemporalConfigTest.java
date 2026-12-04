package com.xbank.harness.orchestration.config;

import com.xbank.harness.compliance.application.port.in.ComplianceUseCase;
import com.xbank.harness.core.harness.AgentHarness;
import com.xbank.harness.core.memory.PersistentMemoryManager;
import com.xbank.harness.governance.application.port.in.GovernanceUseCase;
import com.xbank.harness.ingestion.application.port.in.IngestionUseCase;
import com.xbank.harness.orchestration.adapter.in.temporal.AgentHarnessActivitiesImpl;
import com.xbank.harness.orchestration.adapter.in.temporal.OrchestrationActivitiesImpl;
import com.xbank.harness.orchestration.adapter.in.temporal.RequirementOrchestratorActivitiesImpl;
import com.xbank.harness.quality.application.port.in.QualityUseCase;
import com.xbank.harness.topology.application.port.in.TopologyUseCase;
import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TemporalConfigTest {

    @Test
    void createsTemporalBeansAndRegistersOpenFinanceWorkflowAndActivities() throws Exception {
        TemporalConfig config = new TemporalConfig();

        WorkflowServiceStubs stubs = config.workflowServiceStubs();
        assertNotNull(stubs);
        try {
            WorkflowClient client = config.workflowClient(stubs);
            assertNotNull(client);
            WorkerFactory realFactory = config.workerFactory(client);
            assertNotNull(realFactory);
        } finally {
            stubs.shutdownNow();
        }

        OrchestrationActivitiesImpl activities = config.orchestrationActivities(
                Mockito.mock(IngestionUseCase.class),
                Mockito.mock(TopologyUseCase.class),
                Mockito.mock(ComplianceUseCase.class),
                Mockito.mock(GovernanceUseCase.class),
                Mockito.mock(QualityUseCase.class));
        assertNotNull(activities);

        TestWorkflowEnvironment testEnv = TestWorkflowEnvironment.newInstance();
        try {
            RequirementOrchestratorActivitiesImpl reqActivities = new RequirementOrchestratorActivitiesImpl(
                    (sys, user, tools) -> null);
            AgentHarnessActivitiesImpl harnessActivities = new AgentHarnessActivitiesImpl(
                    new AgentHarness(
                            (sys, user, tools) -> null,
                            List.of(),
                            List.of(),
                            new PersistentMemoryManager(Files.createTempDirectory("xbank-temporal-cfg-"))));

            Worker registered = config.worker(
                    testEnv.getWorkerFactory(),
                    activities,
                    reqActivities,
                    harnessActivities);

            assertNotNull(registered);
            assertEquals(TemporalConfig.TASK_QUEUE, registered.getTaskQueue());
        } finally {
            testEnv.close();
        }
    }
}
