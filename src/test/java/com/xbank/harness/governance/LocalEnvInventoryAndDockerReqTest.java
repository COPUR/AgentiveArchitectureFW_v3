package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.LocalEnvInventoryUseCase;
import com.xbank.harness.governance.application.service.LocalEnvInventoryService;
import com.xbank.harness.governance.domain.DockerRequestDecision;
import com.xbank.harness.governance.domain.DockerRequestVerdict;
import com.xbank.harness.governance.domain.LocalEnvInventoryPolicy;
import com.xbank.harness.governance.domain.LocalEnvInventoryPublication;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.ContainerEntry;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.DiskUsageRow;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.DockerResourceSummary;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.McpClientConnection;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.McpProfileEntry;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.ToolVersionEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Red-first TDD acceptance and unit tests for XBF-21 (UC-XBF-BACKLOG / XBF-FS-BACKLOG / XBF-F-21):
 * Governed local environment inventory (Docker / Docker MCP Toolkit / tools) and [DOCKER-REQ] guardrail policy.
 */
class LocalEnvInventoryAndDockerReqTest {

    private static final Path REPO_ROOT = Path.of("").toAbsolutePath();

    @Test
    void gherkinFeatureForXbf21ExistsWithNonBoilerplateScenarios() throws Exception {
        Path feature = REPO_ROOT.resolve("features/backlog/xbf_21.feature");
        assertTrue(Files.isRegularFile(feature), "features/backlog/xbf_21.feature must exist");
        String content = Files.readString(feature, StandardCharsets.UTF_8);
        assertFalse(content.contains("is implemented as described"), "Boilerplate phrase forbidden");
        assertFalse(content.contains("handles that input"), "Boilerplate phrase forbidden");
        assertTrue(content.contains("@XBF-21"));
        assertTrue(content.contains("@UC-XBF-BACKLOG"));
        assertTrue(content.contains("@XBF-FS-BACKLOG"));
        assertTrue(content.contains("@XBF-F-21"));
        assertTrue(content.contains("DOCKER-REQ"));
        assertTrue(content.contains("LocalEnvInventoryService"));
    }

    @Test
    void rendersAndPersistsAllSixSectionsDeterministicallyWithoutSecrets(@TempDir Path tempDir) {
        LocalEnvInventoryUseCase service = new LocalEnvInventoryService(tempDir, "all", true);
        LocalEnvInventorySnapshot snapshot = validSampleSnapshot();

        LocalEnvInventoryPublication pub = service.publishSnapshot(snapshot);
        assertTrue(pub.accepted());
        assertFalse(pub.idempotent());
        assertEquals("PUBLISHED", pub.code());
        assertNotNull(pub.sha256Hex());
        assertEquals(64, pub.sha256Hex().length());
        assertEquals(1, service.publicationCount());

        String md = pub.renderedMarkdown();
        assertTrue(md.contains("**Repository:** all"));
        assertTrue(md.contains("Kaynak: local-env-sync"));
        assertTrue(md.contains("Env/secret/token değerleri HİÇBİR ZAMAN yazılmaz."));
        assertTrue(md.contains("## 1. Kaneo ve MCP servisleri (agent-squads — KORUMALI)"));
        assertTrue(md.contains("Kaneo API sağlık: HTTP 200 · agent-squads container: 2 çalışıyor, 1 healthy"));
        assertTrue(md.contains("## 2. Diğer çalışan container'lar"));
        assertTrue(md.contains("| ah-acc-db | postgres:16-alpine | Up 21 hours | 5432/tcp |"));
        assertTrue(md.contains("| ah-kaneo | kaneo-agent-squads:local | Up 21 hours (healthy) | 127.0.0.1:5173->5173/tcp |"));
        assertTrue(md.contains("## 3. Docker MCP Toolkit (v0.44.3)"));
        assertTrue(md.contains("Profil `default` (Default Profile): github-official [image], kong [image]"));
        assertTrue(md.contains("- gemini: connected"));
        assertTrue(md.contains("## 4. Docker kaynak ayarları (yalnız okunur; kaynak ayarı değiştirilmez)"));
        assertTrue(md.contains("CPU=6 · Bellek=8.0 GiB"));
        assertTrue(md.contains("## 5. Kurulu araç sürümleri"));
        assertTrue(md.contains("- java: OpenJDK 25.0.5.1"));
        assertTrue(md.contains("## 6. Soru sorma ve işlem isteme"));
        assertTrue(md.contains("[DOCKER-REQ]"));

        Path persisted = tempDir.resolve("local-env-inventory-all.md");
        assertTrue(Files.isRegularFile(persisted));
        assertEquals(md, service.latestRenderedMarkdown("all").orElseThrow());
    }

    @Test
    void republishingEquivalentUnorderedSnapshotIsIdempotentWithoutDuplicateWrites(@TempDir Path tempDir) throws Exception {
        LocalEnvInventoryService service = new LocalEnvInventoryService(tempDir, "all", true);
        LocalEnvInventoryPublication first = service.publishSnapshot(validSampleSnapshot());
        assertTrue(first.accepted());
        assertFalse(first.idempotent());
        assertEquals(1, service.publicationCount());

        // Reversed order of containers, profiles, clients, and tools produces identical canonical output
        LocalEnvInventorySnapshot shuffled = new LocalEnvInventorySnapshot(
                "all",
                "2026-12-25 06:19 (UTC+3)",
                "local-env-sync",
                200,
                List.of(
                        new ContainerEntry("agent-squads-postgres-1", "postgres:16-alpine", "Up 21 hours", false, "5432/tcp"),
                        new ContainerEntry("agent-squads-mcp-platform-agent-1", "kaneo-agent-squads:local", "Up 21 hours (healthy)", true, "127.0.0.1:7105->3100/tcp")
                ),
                List.of(
                        new ContainerEntry("ah-temporal", "temporalio/server:1.32.2", "Up 21 hours", false, "127.0.0.1:7233->7233/tcp"),
                        new ContainerEntry("ah-kaneo", "kaneo-agent-squads:local", "Up 21 hours (healthy)", true, "127.0.0.1:5173->5173/tcp"),
                        new ContainerEntry("ah-acc-db", "postgres:16-alpine", "Up 21 hours", false, "5432/tcp")
                ),
                2,
                "v0.44.3",
                List.of(
                        new McpProfileEntry("dev_workflow", "Dev workflow", List.of("github-official [image]", "atlassian-remote [remote]")),
                        new McpProfileEntry("default", "Default Profile", List.of("kong [image]", "github-official [image]"))
                ),
                List.of(
                        new McpClientConnection("vscode", false, List.of()),
                        new McpClientConnection("gemini", true, List.of("MCP_DOCKER"))
                ),
                new DockerResourceSummary(
                        6,
                        "8.0 GiB",
                        "29.10.2",
                        "Linux Engine",
                        List.of(
                                new DiskUsageRow("Containers", 7, 5, "1.2GB", "0B (0%)"),
                                new DiskUsageRow("Images", 12, 10, "4.5GB", "120MB (2%)")
                        )
                ),
                List.of(
                        new ToolVersionEntry("python3", "Python 3.12.8"),
                        new ToolVersionEntry("java", "OpenJDK 25.0.5.1"),
                        new ToolVersionEntry("docker", "Docker version 29.7.2")
                )
        );

        LocalEnvInventoryPublication second = service.publishSnapshot(shuffled);
        assertTrue(second.accepted());
        assertTrue(second.idempotent());
        assertEquals(first.sha256Hex(), second.sha256Hex());
        assertEquals(first.renderedMarkdown(), second.renderedMarkdown());
        assertEquals(1, service.publicationCount(), "Idempotent re-run must not create duplicate history entries");
        try (var files = Files.list(tempDir)) {
            assertEquals(1L, files.count(), "Idempotent re-run must not create duplicate inventory files");
        }
    }

    @Test
    void rejectsSecretLeaksHeadersCommandLinesPersonalEmailsAndUnhealthyKaneoFailClosed(@TempDir Path tempDir) throws Exception {
        LocalEnvInventoryService service = new LocalEnvInventoryService(tempDir, "all", true);

        // 1. Null snapshot fails closed
        LocalEnvInventoryPublication nullPub = service.publishSnapshot(null);
        assertFalse(nullPub.accepted());
        assertEquals("SNAPSHOT_REQUIRED", nullPub.code());

        // 2. Non-200 Kaneo health fails closed when healthy gate is enabled
        LocalEnvInventorySnapshot unhealthyKaneo = withKaneoStatusAndToolVersion(503, "Docker version 29.7.2");
        LocalEnvInventoryPublication badHealth = service.publishSnapshot(unhealthyKaneo);
        assertFalse(badHealth.accepted());
        assertEquals("KANEO_API_UNHEALTHY", badHealth.code());

        // 3. Embedded GitHub PAT / Bearer secret in tool or port description fails closed
        String syntheticPat = "ghp_" + "A".repeat(36);
        LocalEnvInventorySnapshot leakedPat = withKaneoStatusAndToolVersion(
                200, "gh version 2.103.3 credential=" + syntheticPat);
        LocalEnvInventoryPublication patRes = service.publishSnapshot(leakedPat);
        assertFalse(patRes.accepted());
        assertEquals("SECRET_OR_CREDENTIAL_DETECTED", patRes.code());

        // 4. Embedded Authorization header or MCP client command line fails closed
        String syntheticJwt = String.join(".", "eyJhbGciOiJIUzI1NiJ9", "payload", "sig1234567890123456");
        LocalEnvInventorySnapshot leakedHeader = withMcpClientEntries(
                List.of("Authorization: Bearer " + syntheticJwt));
        LocalEnvInventoryPublication headerRes = service.publishSnapshot(leakedHeader);
        assertFalse(headerRes.accepted());
        assertEquals("SECRET_OR_CREDENTIAL_DETECTED", headerRes.code());

        LocalEnvInventorySnapshot leakedCmdLine = withMcpClientEntries(
                List.of("npx -y @modelcontextprotocol/server-github --api-key secret"));
        LocalEnvInventoryPublication cmdLineRes = service.publishSnapshot(leakedCmdLine);
        assertFalse(cmdLineRes.accepted());
        assertEquals("MCP_CLIENT_COMMAND_OR_HEADER_FORBIDDEN", cmdLineRes.code());

        // 5. Personal email / host home path fails closed (strict anonymity)
        LocalEnvInventorySnapshot leakedPii = withKaneoStatusAndToolVersion(
                200, "configured by operator@company.com in /Users/operator/.docker");
        LocalEnvInventoryPublication piiRes = service.publishSnapshot(leakedPii);
        assertFalse(piiRes.accepted());
        assertEquals("PERSONAL_IDENTITY_OR_PATH_DETECTED", piiRes.code());

        // Verify zero partial files or state written after all rejected attempts
        assertEquals(0, service.publicationCount());
        assertTrue(service.latestRenderedMarkdown("all").isEmpty());
        try (var files = Files.list(tempDir)) {
            assertEquals(0L, files.count(), "Failed-closed validations must write zero partial files");
        }
    }

    @Test
    void evaluatesDockerReqCommandsAcrossDirectApprovalRequiredAndForbiddenCategories() {
        LocalEnvInventoryService service = new LocalEnvInventoryService(
                REPO_ROOT.resolve("target/test-local-env-unused"), "all", true);

        // Happy: valid direct commands (<= 5 lines, req- prefix, bounded mem/cpu)
        DockerRequestDecision direct = service.evaluateDockerRequest(
                "[DOCKER-REQ] check harness smoke logs and run ephemeral probe",
                """
                CMD: ps all
                CMD: logs ah-temporal tail=50
                CMD: run req-harness-probe eclipse-temurin:25-jre-alpine --mem 512m --cpus 1 -- java -version
                CMD: compose xbank-local ps
                CMD: mcp ls
                """);
        assertEquals(DockerRequestVerdict.DIRECT_ALLOWED, direct.verdict());
        assertEquals("DIRECT_ALLOWED", direct.code());
        assertEquals(5, direct.parsedCommands().size());

        // Destructive: requires owner approval via Proposed DEC board card
        DockerRequestDecision destructive = service.evaluateDockerRequest(
                "[DOCKER-REQ] tear down stale stack",
                """
                CMD: compose xbank-local down
                CMD: rmi old-harness:local
                """);
        assertEquals(DockerRequestVerdict.OWNER_APPROVAL_REQUIRED, destructive.verdict());
        assertEquals("OWNER_APPROVAL_REQUIRED", destructive.code());

        DockerRequestDecision rmAndMcpRemove = service.evaluateDockerRequest(
                "[DOCKER-REQ] remove container and mcp entry",
                """
                CMD: rm req-old-probe
                CMD: mcp remove dev_workflow kong
                """);
        assertEquals(DockerRequestVerdict.OWNER_APPROVAL_REQUIRED, rmAndMcpRemove.verdict());

        // Forbidden 1: missing [DOCKER-REQ] header or > 5 CMD lines
        assertEquals("INVALID_DOCKER_REQ_HEADER",
                service.evaluateDockerRequest("please restart docker", "CMD: ps").code());

        DockerRequestDecision tooMany = service.evaluateDockerRequest(
                "[DOCKER-REQ] batch",
                "CMD: ps\nCMD: stats\nCMD: images\nCMD: mcp ls\nCMD: ps all\nCMD: stats");
        assertEquals(DockerRequestVerdict.FORBIDDEN, tooMany.verdict());
        assertEquals("MAX_COMMANDS_EXCEEDED", tooMany.code());

        // Forbidden 2: touching protected agent-squads-* containers
        DockerRequestDecision touchProtected = service.evaluateDockerRequest(
                "[DOCKER-REQ] restart kaneo mcp",
                "CMD: restart agent-squads-mcp-platform-agent-1");
        assertEquals(DockerRequestVerdict.FORBIDDEN, touchProtected.verdict());
        assertEquals("PROTECTED_CONTAINER_MUTATION_FORBIDDEN", touchProtected.code());

        // Forbidden 3: system/volume prune or volume rm
        for (String badCmd : List.of("CMD: system prune", "CMD: volume prune", "CMD: volume rm pgdata")) {
            DockerRequestDecision pruneRes = service.evaluateDockerRequest("[DOCKER-REQ] cleanup", badCmd);
            assertEquals(DockerRequestVerdict.FORBIDDEN, pruneRes.verdict());
            assertEquals("PRUNE_OR_VOLUME_RM_FORBIDDEN", pruneRes.code());
        }

        // Forbidden 4: --privileged, docker.sock, or host volume mount
        for (String escapeCmd : List.of(
                "CMD: run req-bad alpine --privileged",
                "CMD: run req-bad alpine -v /var/run/docker.sock:/var/run/docker.sock",
                "CMD: run req-bad alpine --volume /etc:/host-etc")) {
            DockerRequestDecision escRes = service.evaluateDockerRequest("[DOCKER-REQ] escape", escapeCmd);
            assertEquals(DockerRequestVerdict.FORBIDDEN, escRes.verdict());
            assertEquals("PRIVILEGED_OR_HOST_MOUNT_FORBIDDEN", escRes.code());
        }

        // Forbidden 5: container run without req- prefix or exceeding 512m / 1 cpu cap
        DockerRequestDecision badPrefix = service.evaluateDockerRequest(
                "[DOCKER-REQ] adhoc container",
                "CMD: run custom-probe alpine");
        assertEquals(DockerRequestVerdict.FORBIDDEN, badPrefix.verdict());
        assertEquals("RUN_NAME_PREFIX_REQUIRED", badPrefix.code());

        String syntheticEnvSecret = "ghp_" + "x".repeat(32);
        DockerRequestDecision secretEnv = service.evaluateDockerRequest(
                "[DOCKER-REQ] pass secret env",
                "CMD: run req-probe alpine --env WORKER_CRED=" + syntheticEnvSecret);
        assertEquals(DockerRequestVerdict.FORBIDDEN, secretEnv.verdict());
        assertEquals("SECRET_OR_ENV_INSPECTION_FORBIDDEN", secretEnv.code());

        // Forbidden 6: unknown verb or non-CMD body line
        assertEquals("INVALID_COMMAND_LINE",
                service.evaluateDockerRequest("[DOCKER-REQ] raw shell", "docker system df").code());
        assertEquals("UNSUPPORTED_DOCKER_REQ_VERB",
                service.evaluateDockerRequest("[DOCKER-REQ] exec shell", "CMD: exec ah-kaneo sh").code());
    }

    @Test
    void domainValidationGuardsNullsAndEdgeCasesCleanly() {
        assertThrows(IllegalArgumentException.class, () -> new LocalEnvInventoryPolicy(0));
        LocalEnvInventoryPolicy policy = new LocalEnvInventoryPolicy(5);

        assertEquals(DockerRequestVerdict.FORBIDDEN,
                policy.evaluateDockerRequest("[DOCKER-REQ] empty", "   ").verdict());
        assertEquals(DockerRequestVerdict.DIRECT_ALLOWED,
                policy.evaluateDockerRequest("[DOCKER-REQ] inspect and pull",
                        "CMD: inspect ah-acc-db\nCMD: pull postgres:16-alpine\nCMD: mcp add default catalog://openapi").verdict());
        assertEquals(DockerRequestVerdict.FORBIDDEN,
                policy.evaluateDockerRequest("[DOCKER-REQ] inspect protected",
                        "CMD: stop agent-squads-postgres-1").verdict());

        LocalEnvInventoryService springStyleService = new LocalEnvInventoryService(
                REPO_ROOT.resolve("target/test-local-env-spring-ctor").toString(), " ", true, 5);
        assertTrue(springStyleService.latestRenderedMarkdown(null).isEmpty());
    }

    private static LocalEnvInventorySnapshot validSampleSnapshot() {
        return new LocalEnvInventorySnapshot(
                "all",
                "2026-12-25 06:19 (UTC+3)",
                "local-env-sync",
                200,
                List.of(
                        new ContainerEntry("agent-squads-mcp-platform-agent-1", "kaneo-agent-squads:local", "Up 21 hours (healthy)", true, "127.0.0.1:7105->3100/tcp"),
                        new ContainerEntry("agent-squads-postgres-1", "postgres:16-alpine", "Up 21 hours", false, "5432/tcp")
                ),
                List.of(
                        new ContainerEntry("ah-acc-db", "postgres:16-alpine", "Up 21 hours", false, "5432/tcp"),
                        new ContainerEntry("ah-kaneo", "kaneo-agent-squads:local", "Up 21 hours (healthy)", true, "127.0.0.1:5173->5173/tcp"),
                        new ContainerEntry("ah-temporal", "temporalio/server:1.32.2", "Up 21 hours", false, "127.0.0.1:7233->7233/tcp")
                ),
                2,
                "v0.44.3",
                List.of(
                        new McpProfileEntry("default", "Default Profile", List.of("github-official [image]", "kong [image]")),
                        new McpProfileEntry("dev_workflow", "Dev workflow", List.of("atlassian-remote [remote]", "github-official [image]"))
                ),
                List.of(
                        new McpClientConnection("gemini", true, List.of("MCP_DOCKER")),
                        new McpClientConnection("vscode", false, List.of())
                ),
                new DockerResourceSummary(
                        6,
                        "8.0 GiB",
                        "29.10.2",
                        "Linux Engine",
                        List.of(
                                new DiskUsageRow("Images", 12, 10, "4.5GB", "120MB (2%)"),
                                new DiskUsageRow("Containers", 7, 5, "1.2GB", "0B (0%)")
                        )
                ),
                List.of(
                        new ToolVersionEntry("docker", "Docker version 29.7.2"),
                        new ToolVersionEntry("java", "OpenJDK 25.0.5.1"),
                        new ToolVersionEntry("python3", "Python 3.12.8")
                )
        );
    }

    private static LocalEnvInventorySnapshot withKaneoStatusAndToolVersion(int kaneoStatus, String toolVersion) {
        LocalEnvInventorySnapshot base = validSampleSnapshot();
        return new LocalEnvInventorySnapshot(
                base.repositoryScope(),
                base.updatedAtDisplay(),
                base.sourceJob(),
                kaneoStatus,
                base.protectedContainers(),
                base.otherRunningContainers(),
                base.stoppedContainersCount(),
                base.mcpToolkitVersion(),
                base.mcpProfiles(),
                base.mcpClients(),
                base.resourceSummary(),
                List.of(new ToolVersionEntry("tool-check", toolVersion))
        );
    }

    private static LocalEnvInventorySnapshot withMcpClientEntries(List<String> entries) {
        LocalEnvInventorySnapshot base = validSampleSnapshot();
        return new LocalEnvInventorySnapshot(
                base.repositoryScope(),
                base.updatedAtDisplay(),
                base.sourceJob(),
                base.kaneoApiHttpStatus(),
                base.protectedContainers(),
                base.otherRunningContainers(),
                base.stoppedContainersCount(),
                base.mcpToolkitVersion(),
                base.mcpProfiles(),
                List.of(new McpClientConnection("gemini", true, entries)),
                base.resourceSummary(),
                base.installedTools()
        );
    }
}
