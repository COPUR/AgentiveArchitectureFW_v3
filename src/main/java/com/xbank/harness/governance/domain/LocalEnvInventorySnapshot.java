package com.xbank.harness.governance.domain;

import java.util.List;

/**
 * Immutable canonical domain snapshot representing a {@code [LOCAL-ENV]} inventory report
 * (Docker containers, protected agent-squads MCP services, Docker MCP Toolkit profiles/clients,
 * read-only Docker resource settings, and installed tool versions).
 */
public record LocalEnvInventorySnapshot(
        String repositoryScope,
        String updatedAtDisplay,
        String sourceJob,
        int kaneoApiHttpStatus,
        List<ContainerEntry> protectedContainers,
        List<ContainerEntry> otherRunningContainers,
        int stoppedContainersCount,
        String mcpToolkitVersion,
        List<McpProfileEntry> mcpProfiles,
        List<McpClientConnection> mcpClients,
        DockerResourceSummary resourceSummary,
        List<ToolVersionEntry> installedTools
) {

    public LocalEnvInventorySnapshot {
        protectedContainers = protectedContainers == null ? List.of() : List.copyOf(protectedContainers);
        otherRunningContainers = otherRunningContainers == null ? List.of() : List.copyOf(otherRunningContainers);
        mcpProfiles = mcpProfiles == null ? List.of() : List.copyOf(mcpProfiles);
        mcpClients = mcpClients == null ? List.of() : List.copyOf(mcpClients);
        installedTools = installedTools == null ? List.of() : List.copyOf(installedTools);
    }

    public record ContainerEntry(
            String name,
            String image,
            String status,
            boolean healthy,
            String ports
    ) {
    }

    public record McpProfileEntry(
            String profileId,
            String displayName,
            List<String> servers
    ) {
        public McpProfileEntry {
            servers = servers == null ? List.of() : List.copyOf(servers);
        }
    }

    public record McpClientConnection(
            String clientName,
            boolean connected,
            List<String> registeredEntries
    ) {
        public McpClientConnection {
            registeredEntries = registeredEntries == null ? List.of() : List.copyOf(registeredEntries);
        }
    }

    public record DockerResourceSummary(
            int cpuLimit,
            String memoryLimitDisplay,
            String dockerEngineVersion,
            String platformDisplay,
            List<DiskUsageRow> diskUsageRows
    ) {
        public DockerResourceSummary {
            diskUsageRows = diskUsageRows == null ? List.of() : List.copyOf(diskUsageRows);
        }
    }

    public record DiskUsageRow(
            String type,
            int total,
            int active,
            String sizeDisplay,
            String reclaimableDisplay
    ) {
    }

    public record ToolVersionEntry(
            String toolName,
            String versionDisplay
    ) {
    }
}
