package com.xbank.harness.core.config;

import com.xbank.harness.core.harness.AgentHarness;
import com.xbank.harness.core.harness.LlmProvider;
import com.xbank.harness.core.memory.PersistentMemoryManager;
import com.xbank.harness.orchestration.adapter.in.temporal.AgentHarnessActivitiesImpl;
import com.xbank.harness.orchestration.adapter.in.temporal.OpenFinanceWorkflow;
import com.xbank.harness.orchestration.adapter.in.temporal.OpenFinanceWorkflowImpl;
import com.xbank.harness.orchestration.adapter.in.temporal.RequirementOrchestratorActivitiesImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Red-first TDD tests for XBF-20 / EAF-US-017:
 * Externalize AgentConfiguration (system prompts, allowed tools, permissions)
 * out of hardcoded OpenFinanceWorkflowImpl fields into YAML/ConfigMap properties
 * keyed by agent ID and task type.
 */
class ExternalizedAgentConfigurationTest {

    private static final Path REPO_ROOT = Path.of("").toAbsolutePath();

    @Test
    void gherkinFeatureForXbf20ExistsWithNonBoilerplateScenarios() throws Exception {
        Path feature = REPO_ROOT.resolve("features/backlog/xbf_20.feature");
        assertTrue(Files.isRegularFile(feature), "features/backlog/xbf_20.feature must exist");
        String content = Files.readString(feature, StandardCharsets.UTF_8);
        assertFalse(content.contains("is implemented as described"));
        assertFalse(content.contains("handles that input"));
        assertTrue(content.contains("@XBF-20"));
        assertTrue(content.contains("@EAF-US-017"));
        assertTrue(content.contains("OpenFinanceWorkflowImpl"));
        assertTrue(content.contains("ConfigMap"));
    }

    @Test
    void openFinanceWorkflowImplContainsNoHardcodedAgentPromptToolsOrPermissions() throws Exception {
        Path wfFile = REPO_ROOT.resolve(
                "src/main/java/com/xbank/harness/orchestration/adapter/in/temporal/OpenFinanceWorkflowImpl.java");
        String source = Files.readString(wfFile, StandardCharsets.UTF_8);
        assertFalse(source.contains("You are an autonomous agent responsible for orchestrating Open Finance tasks."),
                "System prompt must not be hardcoded in OpenFinanceWorkflowImpl");
        assertFalse(source.contains("setEnabledTools("),
                "Enabled tools must not be hardcoded in OpenFinanceWorkflowImpl");
        assertFalse(source.contains("setPermissions("),
                "Permissions must not be hardcoded in OpenFinanceWorkflowImpl");
        assertFalse(source.contains("query_alfabet_cmdb"),
                "Tool identifiers must not be hardcoded in OpenFinanceWorkflowImpl");
        assertFalse(source.contains("READ_CMDB"),
                "Permission identifiers must not be hardcoded in OpenFinanceWorkflowImpl");
    }

    @Test
    void loadsAgentConfigurationsFromYamlKeyedByAgentIdAndTaskTypeAndFailsClosedOnInvalid(@TempDir Path tempDir) throws Exception {
        Path yamlPath = tempDir.resolve("agent-configmap.yaml");
        Files.writeString(yamlPath, """
                agents:
                  default-agent-id: open-finance-agent-1
                  default-task-type: default
                  profiles:
                    open-finance-agent-1:
                      default:
                        system-prompt: "Externalized default Open Finance prompt."
                        enabled-tools:
                          - query_alfabet_cmdb
                          - create_jira_ticket
                        permissions:
                          - READ_CMDB
                          - WRITE_JIRA
                      compliance-review:
                        system-prompt: "Externalized regulatory compliance prompt."
                        enabled-tools:
                          - search_vector_database
                        permissions:
                          - READ_RULES
                """, StandardCharsets.UTF_8);

        ConfigurationManager manager = ConfigurationManager.fromYamlFile(yamlPath);

        AgentConfiguration defaultCfg = manager.getConfiguration("open-finance-agent-1", "default");
        assertEquals("open-finance-agent-1", defaultCfg.getAgentId());
        assertEquals("Externalized default Open Finance prompt.", defaultCfg.getSystemPrompt());
        assertEquals(List.of("query_alfabet_cmdb", "create_jira_ticket"), defaultCfg.getEnabledTools());
        assertEquals(List.of("READ_CMDB", "WRITE_JIRA"), defaultCfg.getPermissions());

        AgentConfiguration complianceCfg = manager.getConfiguration("open-finance-agent-1", "compliance-review");
        assertEquals("Externalized regulatory compliance prompt.", complianceCfg.getSystemPrompt());
        assertEquals(List.of("search_vector_database"), complianceCfg.getEnabledTools());
        assertEquals(List.of("READ_RULES"), complianceCfg.getPermissions());

        // Idempotent lookup returns defensive copies
        AgentConfiguration repeat = manager.getConfiguration("open-finance-agent-1", "compliance-review");
        assertNotSame(complianceCfg, repeat);
        assertEquals(complianceCfg.getSystemPrompt(), repeat.getSystemPrompt());
        assertEquals(complianceCfg.getEnabledTools(), repeat.getEnabledTools());

        // Unknown agent ID, unknown task type, or blank agent ID fail closed
        assertThrows(IllegalArgumentException.class, () -> manager.getConfiguration(" ", "default"));
        assertThrows(IllegalArgumentException.class, () -> manager.getConfiguration("unknown-agent", "default"));
        assertThrows(IllegalArgumentException.class, () -> manager.getConfiguration("open-finance-agent-1", "unknown-task"));

        // Malformed YAML with blank system-prompt fails closed at load time
        Path badYaml = tempDir.resolve("bad-agent-config.yaml");
        Files.writeString(badYaml, """
                agents:
                  profiles:
                    broken-agent:
                      default:
                        system-prompt: "   "
                        enabled-tools: []
                        permissions: []
                """, StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> ConfigurationManager.fromYamlFile(badYaml));
    }

    @Test
    void openFinanceWorkflowResolvesExternalizedConfigByAgentIdAndTaskTypeInTemporalTestEnv(@TempDir Path tempDir) throws Exception {
        Path configMapYaml = tempDir.resolve("configmap-agents.yaml");
        Files.writeString(configMapYaml, """
                agents:
                  default-agent-id: open-finance-agent-1
                  default-task-type: default
                  profiles:
                    open-finance-agent-1:
                      default:
                        system-prompt: "CONFIGMAP_DEFAULT_PROMPT"
                        enabled-tools:
                          - query_alfabet_cmdb
                        permissions:
                          - READ_CMDB
                      compliance-review:
                        system-prompt: "CONFIGMAP_COMPLIANCE_PROMPT"
                        enabled-tools:
                          - search_vector_database
                        permissions:
                          - READ_RULES
                """, StandardCharsets.UTF_8);

        ConfigurationManager externalManager = ConfigurationManager.fromYamlFile(configMapYaml);
        List<String> observedPrompts = Collections.synchronizedList(new ArrayList<>());

        LlmProvider prdLlm = (sys, user, tools) -> new LlmProvider.ModelResponse(
                false,
                null,
                null,
                "[{\"taskId\":\"T-CFG-1\",\"description\":\"Check CBUAE rule\",\"agentId\":\"open-finance-agent-1\",\"taskType\":\"compliance-review\",\"status\":\"PENDING\"},"
                        + "{\"taskId\":\"T-CFG-2\",\"description\":\"Default task\",\"status\":\"PENDING\"}]");
        LlmProvider harnessLlm = (sys, user, tools) -> {
            observedPrompts.add(sys);
            return new LlmProvider.ModelResponse(false, null, null, "DONE:" + sys);
        };

        AgentHarness realHarness = new AgentHarness(
                harnessLlm,
                Collections.emptyList(),
                Collections.emptyList(),
                new PersistentMemoryManager(tempDir.resolve("mem")));

        TestWorkflowEnvironment testEnv = TestWorkflowEnvironment.newInstance();
        try {
            Worker worker = testEnv.newWorker("OpenFinanceExternalConfigQueue");
            worker.registerWorkflowImplementationTypes(OpenFinanceWorkflowImpl.class);
            worker.registerActivitiesImplementations(
                    new RequirementOrchestratorActivitiesImpl(prdLlm),
                    new AgentHarnessActivitiesImpl(realHarness, externalManager));
            testEnv.start();

            WorkflowClient client = testEnv.getWorkflowClient();
            OpenFinanceWorkflow wf = client.newWorkflowStub(
                    OpenFinanceWorkflow.class,
                    WorkflowOptions.newBuilder()
                            .setTaskQueue("OpenFinanceExternalConfigQueue")
                            .setWorkflowId("wf-ext-cfg-1")
                            .build());

            String report = wf.executeOpenFinanceCycle("PRD: Externalized agent config");
            assertTrue(report.contains("DONE:CONFIGMAP_COMPLIANCE_PROMPT"));
            assertTrue(report.contains("DONE:CONFIGMAP_DEFAULT_PROMPT"));
            assertEquals(List.of("CONFIGMAP_COMPLIANCE_PROMPT", "CONFIGMAP_DEFAULT_PROMPT"), observedPrompts);
        } finally {
            testEnv.close();
        }
    }

    @Test
    void kubernetesConfigMapAndDeploymentWireExternalizedAgentConfiguration() throws Exception {
        Path cmPath = REPO_ROOT.resolve("infrastructure/k8s/01a-agent-configmap.yaml");
        Path depPath = REPO_ROOT.resolve("infrastructure/k8s/01-deployment.yaml");
        assertTrue(Files.isRegularFile(cmPath), "infrastructure/k8s/01a-agent-configmap.yaml must exist");

        String cm = Files.readString(cmPath, StandardCharsets.UTF_8);
        assertTrue(cm.contains("kind: ConfigMap"));
        assertTrue(cm.contains("xbank-agent-profiles"));
        assertTrue(cm.contains("open-finance-agent-1"));
        assertTrue(cm.contains("compliance-review"));

        String dep = Files.readString(depPath, StandardCharsets.UTF_8);
        assertTrue(dep.contains("xbank-agent-profiles"));
        assertTrue(dep.contains("SPRING_CONFIG_ADDITIONAL_LOCATION"));
    }
}
