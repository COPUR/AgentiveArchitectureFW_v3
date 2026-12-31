package com.xbank.harness.governance.domain;

import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.ContainerEntry;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.DiskUsageRow;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.DockerResourceSummary;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.McpClientConnection;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.McpProfileEntry;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot.ToolVersionEntry;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure domain validator, canonical Markdown renderer, and {@code [DOCKER-REQ]} guardrail policy
 * for {@code XBF-21} ({@code [LOCAL-ENV]} inventory governance).
 */
public class LocalEnvInventoryPolicy {

    private static final Pattern SECRET_VALUE_PATTERN = Pattern.compile(
            "(?i)(?:ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|sk-[A-Za-z0-9]{20,}|"
                    + "AKIA[0-9A-Z]{16}|Bearer\\s+[A-Za-z0-9._-]{16,}|"
                    + "(?:token|secret|password|api[_-]?key|authorization)\\s*[:=]\\s*\\S+)"
    );
    private static final Pattern PERSONAL_EMAIL_OR_HOME_PATH_PATTERN = Pattern.compile(
            "(?:[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})|(?:(?:/home/|/Users/)[A-Za-z0-9._-]+)"
    );
    private static final Pattern MCP_COMMAND_OR_HEADER_PATTERN = Pattern.compile(
            "(?i)(?:^\\s*(?:npx|node|python3?|docker|uvx|sh|bash)\\b|--api-key|--token|x-api-key:|cookie:)"
    );
    private static final Pattern HOST_MOUNT_FLAG_PATTERN = Pattern.compile(
            "(?:^|\\s)(?:-v|--volume|--mount)(?:=|\\s+)\\S+"
    );
    private static final Set<String> DIRECT_SINGLE_VERBS = Set.of(
            "ps", "inspect", "logs", "stats", "images", "start", "stop", "restart", "pull"
    );
    private static final Set<String> COMPOSE_DIRECT_ACTIONS = Set.of(
            "up", "stop", "restart", "ps", "logs", "build"
    );

    private final int maxCommandsPerRequest;
    private final boolean requireHealthyKaneo;

    public LocalEnvInventoryPolicy(int maxCommandsPerRequest) {
        this(maxCommandsPerRequest, true);
    }

    public LocalEnvInventoryPolicy(int maxCommandsPerRequest, boolean requireHealthyKaneo) {
        if (maxCommandsPerRequest < 1 || maxCommandsPerRequest > 20) {
            throw new IllegalArgumentException("maxCommandsPerRequest must be between 1 and 20");
        }
        this.maxCommandsPerRequest = maxCommandsPerRequest;
        this.requireHealthyKaneo = requireHealthyKaneo;
    }

    public LocalEnvInventoryPublication validateAndRender(LocalEnvInventorySnapshot snapshot) {
        if (snapshot == null) {
            return LocalEnvInventoryPublication.rejected("SNAPSHOT_REQUIRED", "LocalEnvInventorySnapshot must not be null.");
        }
        if (isBlank(snapshot.repositoryScope()) || isBlank(snapshot.updatedAtDisplay()) || isBlank(snapshot.sourceJob())
                || isBlank(snapshot.mcpToolkitVersion()) || snapshot.resourceSummary() == null
                || snapshot.stoppedContainersCount() < 0) {
            return LocalEnvInventoryPublication.rejected(
                    "INVALID_SNAPSHOT_METADATA",
                    "Repository scope, update timestamp, source job, MCP toolkit version, and resource summary are required.");
        }
        if (requireHealthyKaneo && snapshot.kaneoApiHttpStatus() != 200) {
            return LocalEnvInventoryPublication.rejected(
                    "KANEO_API_UNHEALTHY",
                    "Kaneo API health must be HTTP 200 before publishing inventory (observed " + snapshot.kaneoApiHttpStatus() + ").");
        }

        List<String> allFields = collectInspectableStrings(snapshot);
        for (String text : allFields) {
            if (SECRET_VALUE_PATTERN.matcher(text).find()) {
                return LocalEnvInventoryPublication.rejected(
                        "SECRET_OR_CREDENTIAL_DETECTED",
                        "Secret, token, password, or Authorization header detected; inventory never writes credentials.");
            }
            if (PERSONAL_EMAIL_OR_HOME_PATH_PATTERN.matcher(text).find()) {
                return LocalEnvInventoryPublication.rejected(
                        "PERSONAL_IDENTITY_OR_PATH_DETECTED",
                        "Personal email or user home path detected in inventory snapshot.");
            }
        }

        for (McpClientConnection client : snapshot.mcpClients()) {
            for (String entry : client.registeredEntries()) {
                if (MCP_COMMAND_OR_HEADER_PATTERN.matcher(entry).find() || entry.trim().contains(" ")) {
                    return LocalEnvInventoryPublication.rejected(
                            "MCP_CLIENT_COMMAND_OR_HEADER_FORBIDDEN",
                            "MCP client connections may only list entry names/states, never command or header lines.");
                }
            }
        }

        String rendered = renderCanonicalMarkdown(snapshot);
        String digest = sha256Hex(rendered);
        return LocalEnvInventoryPublication.published(digest, rendered);
    }

    public DockerRequestDecision evaluateDockerRequest(String requestHeader, String requestBody) {
        if (isBlank(requestHeader) || !requestHeader.trim().startsWith("[DOCKER-REQ] ")) {
            return DockerRequestDecision.forbidden(
                    "INVALID_DOCKER_REQ_HEADER",
                    "Request title or first line must start with '[DOCKER-REQ] <summary>'.");
        }
        if (isBlank(requestBody)) {
            return DockerRequestDecision.forbidden(
                    "EMPTY_DOCKER_REQ_BODY",
                    "At least one 'CMD: <verb> <args>' line is required.");
        }

        List<String> commands = new ArrayList<>();
        for (String rawLine : requestBody.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (!line.startsWith("CMD:")) {
                return DockerRequestDecision.forbidden(
                        "INVALID_COMMAND_LINE",
                        "Every non-empty request line must begin with 'CMD: <verb> <args>'.");
            }
            String cmd = line.substring("CMD:".length()).trim();
            if (cmd.isEmpty()) {
                return DockerRequestDecision.forbidden("INVALID_COMMAND_LINE", "CMD line must include a verb.");
            }
            commands.add(cmd);
        }

        if (commands.isEmpty()) {
            return DockerRequestDecision.forbidden("EMPTY_DOCKER_REQ_BODY", "At least one CMD line is required.");
        }
        if (commands.size() > maxCommandsPerRequest) {
            return DockerRequestDecision.forbidden(
                    "MAX_COMMANDS_EXCEEDED",
                    "At most " + maxCommandsPerRequest + " sequential CMD lines are permitted per request.");
        }

        boolean requiresOwnerApproval = false;
        for (String cmd : commands) {
            DockerRequestDecision lineCheck = evaluateSingleCommand(cmd);
            if (lineCheck.verdict() == DockerRequestVerdict.FORBIDDEN) {
                return lineCheck;
            }
            if (lineCheck.verdict() == DockerRequestVerdict.OWNER_APPROVAL_REQUIRED) {
                requiresOwnerApproval = true;
            }
        }

        if (requiresOwnerApproval) {
            return DockerRequestDecision.approvalRequired(
                    commands,
                    "Destructive operation requires Proposed DEC board card and explicit owner acceptance.");
        }
        return DockerRequestDecision.directAllowed(commands);
    }

    private DockerRequestDecision evaluateSingleCommand(String cmd) {
        String lower = cmd.toLowerCase(Locale.ROOT);
        String[] tokens = cmd.split("\\s+");
        String verb = tokens[0].toLowerCase(Locale.ROOT);

        if (lower.contains("agent-squads")) {
            return DockerRequestDecision.forbidden(
                    "PROTECTED_CONTAINER_MUTATION_FORBIDDEN",
                    "Protected agent-squads-* services (Kaneo, Postgres, MCP) must never be modified.");
        }
        if (lower.contains("--privileged") || lower.contains("docker.sock")
                || HOST_MOUNT_FLAG_PATTERN.matcher(lower).find()) {
            return DockerRequestDecision.forbidden(
                    "PRIVILEGED_OR_HOST_MOUNT_FORBIDDEN",
                    "Privileged containers, docker.sock access, and host directory mounts are forbidden.");
        }
        if (SECRET_VALUE_PATTERN.matcher(cmd).find() || verb.equals("env") || lower.contains("printenv")) {
            return DockerRequestDecision.forbidden(
                    "SECRET_OR_ENV_INSPECTION_FORBIDDEN",
                    "Reading or passing secret/token values in DOCKER-REQ commands is forbidden.");
        }
        if ((verb.equals("system") && tokens.length > 1 && tokens[1].equalsIgnoreCase("prune"))
                || (verb.equals("volume") && tokens.length > 1
                && (tokens[1].equalsIgnoreCase("prune") || tokens[1].equalsIgnoreCase("rm")))) {
            return DockerRequestDecision.forbidden(
                    "PRUNE_OR_VOLUME_RM_FORBIDDEN",
                    "system/volume prune and volume rm are strictly forbidden.");
        }

        if (verb.equals("rm") || verb.equals("rmi")) {
            if (tokens.length < 2) {
                return DockerRequestDecision.forbidden("INVALID_COMMAND_LINE", verb + " requires a target argument.");
            }
            return DockerRequestDecision.approvalRequired(List.of(cmd), "Destructive rm/rmi requires owner approval.");
        }

        if (verb.equals("run")) {
            if (tokens.length < 3) {
                return DockerRequestDecision.forbidden("INVALID_COMMAND_LINE", "run requires <req-name> and <image>.");
            }
            String containerName = tokens[1];
            if (!containerName.startsWith("req-")) {
                return DockerRequestDecision.forbidden(
                        "RUN_NAME_PREFIX_REQUIRED",
                        "Ephemeral containers started via DOCKER-REQ must begin with 'req-'.");
            }
            return DockerRequestDecision.directAllowed(List.of(cmd));
        }

        if (verb.equals("compose")) {
            if (tokens.length < 3) {
                return DockerRequestDecision.forbidden("INVALID_COMMAND_LINE", "compose requires <stack> and <action>.");
            }
            String action = tokens[2].toLowerCase(Locale.ROOT);
            if (action.equals("down")) {
                return DockerRequestDecision.approvalRequired(List.of(cmd), "compose down requires owner approval.");
            }
            if (COMPOSE_DIRECT_ACTIONS.contains(action)) {
                return DockerRequestDecision.directAllowed(List.of(cmd));
            }
            return DockerRequestDecision.forbidden("UNSUPPORTED_DOCKER_REQ_VERB", "Unsupported compose action: " + action);
        }

        if (verb.equals("mcp")) {
            if (tokens.length < 2) {
                return DockerRequestDecision.forbidden("INVALID_COMMAND_LINE", "mcp requires subcommand ls|add|remove.");
            }
            String sub = tokens[1].toLowerCase(Locale.ROOT);
            if (sub.equals("ls") || (sub.equals("add") && tokens.length >= 4)) {
                return DockerRequestDecision.directAllowed(List.of(cmd));
            }
            if (sub.equals("remove") && tokens.length >= 4) {
                return DockerRequestDecision.approvalRequired(List.of(cmd), "mcp remove requires owner approval.");
            }
            return DockerRequestDecision.forbidden("UNSUPPORTED_DOCKER_REQ_VERB", "Unsupported mcp subcommand: " + sub);
        }

        if (DIRECT_SINGLE_VERBS.contains(verb)) {
            return DockerRequestDecision.directAllowed(List.of(cmd));
        }

        return DockerRequestDecision.forbidden("UNSUPPORTED_DOCKER_REQ_VERB", "Unsupported DOCKER-REQ verb: " + verb);
    }

    private String renderCanonicalMarkdown(LocalEnvInventorySnapshot s) {
        List<ContainerEntry> sortedProtected = s.protectedContainers().stream()
                .sorted(Comparator.comparing(ContainerEntry::name))
                .toList();
        List<ContainerEntry> sortedOther = s.otherRunningContainers().stream()
                .sorted(Comparator.comparing(ContainerEntry::name))
                .toList();
        List<McpProfileEntry> sortedProfiles = s.mcpProfiles().stream()
                .sorted(Comparator.comparing(McpProfileEntry::profileId))
                .toList();
        List<McpClientConnection> sortedClients = s.mcpClients().stream()
                .sorted(Comparator.comparing(McpClientConnection::clientName))
                .toList();
        List<ToolVersionEntry> sortedTools = s.installedTools().stream()
                .sorted(Comparator.comparing(ToolVersionEntry::toolName))
                .toList();
        List<DiskUsageRow> sortedDisk = s.resourceSummary().diskUsageRows().stream()
                .sorted(Comparator.comparing(DiskUsageRow::type))
                .toList();

        long healthyProtected = sortedProtected.stream().filter(ContainerEntry::healthy).count();
        int runningCount = sortedProtected.size() + sortedOther.size();
        int totalCount = runningCount + s.stoppedContainersCount();

        StringBuilder sb = new StringBuilder(2048);
        sb.append("**Repository:** ").append(s.repositoryScope().trim()).append("\n\n");
        sb.append("Son güncelleme: ").append(s.updatedAtDisplay().trim())
                .append(" · Kaynak: ").append(s.sourceJob().trim())
                .append(" · Env/secret/token değerleri HİÇBİR ZAMAN yazılmaz.\n\n");

        sb.append("## 1. Kaneo ve MCP servisleri (agent-squads — KORUMALI)\n");
        sb.append("Kaneo API sağlık: HTTP ").append(s.kaneoApiHttpStatus())
                .append(" · agent-squads container: ").append(sortedProtected.size())
                .append(" çalışıyor, ").append(healthyProtected).append(" healthy\n\n");
        appendContainerTable(sb, sortedProtected);
        sb.append("\n");

        sb.append("## 2. Diğer çalışan container'lar\n");
        appendContainerTable(sb, sortedOther);
        sb.append("\nToplam container: ").append(totalCount)
                .append(" (çalışan ").append(runningCount)
                .append(", durmuş ").append(s.stoppedContainersCount()).append(").\n\n");

        sb.append("## 3. Docker MCP Toolkit (").append(s.mcpToolkitVersion().trim()).append(")\n");
        for (McpProfileEntry profile : sortedProfiles) {
            List<String> sortedServers = profile.servers().stream().sorted().toList();
            sb.append("- Profil `").append(profile.profileId().trim()).append("` (")
                    .append(profile.displayName().trim()).append("): ")
                    .append(String.join(", ", sortedServers)).append("\n");
        }
        sb.append("\nİstemci bağlantıları (yalnız ad/durum; komut ve başlık satırları yazılmaz):\n");
        for (McpClientConnection client : sortedClients) {
            sb.append("- ").append(client.clientName().trim()).append(": ")
                    .append(client.connected() ? "connected" : "disconnected").append("\n");
            for (String entry : client.registeredEntries().stream().sorted().toList()) {
                sb.append("  - girdi: ").append(entry.trim()).append("\n");
            }
        }
        sb.append("\n");

        DockerResourceSummary res = s.resourceSummary();
        sb.append("## 4. Docker kaynak ayarları (yalnız okunur; kaynak ayarı değiştirilmez)\n");
        sb.append("CPU=").append(res.cpuLimit())
                .append(" · Bellek=").append(res.memoryLimitDisplay().trim())
                .append(" · Docker=").append(res.dockerEngineVersion().trim())
                .append(" · ").append(res.platformDisplay().trim()).append("\n");
        sb.append("```\n");
        sb.append(String.format(Locale.ROOT, "%-15s %-9s %-9s %-9s %s%n",
                "TYPE", "TOTAL", "ACTIVE", "SIZE", "RECLAIMABLE"));
        for (DiskUsageRow row : sortedDisk) {
            sb.append(String.format(Locale.ROOT, "%-15s %-9d %-9d %-9s %s%n",
                    row.type().trim(), row.total(), row.active(),
                    row.sizeDisplay().trim(), row.reclaimableDisplay().trim()));
        }
        sb.append("```\n\n");

        sb.append("## 5. Kurulu araç sürümleri\n");
        for (ToolVersionEntry tool : sortedTools) {
            sb.append("- ").append(tool.toolName().trim()).append(": ")
                    .append(tool.versionDisplay().trim()).append("\n");
        }
        sb.append("\n");

        sb.append("## 6. Soru sorma ve işlem isteme (r/w, governed `[DOCKER-REQ]` protokolü)\n");
        sb.append("Ajanlar Docker'a DOĞRUDAN dokunmaz. Kart yorumuna `[DOCKER-REQ] <özet>` ve en çok ")
                .append(maxCommandsPerRequest)
                .append(" adet `CMD: <fiil> <argümanlar>` satırı yazılır; `agent-squads-*` korumalıdır, ")
                .append("`system/volume prune`, `volume rm`, `--privileged`, `docker.sock` ve secret/env okuma reddedilir.\n");

        return sb.toString();
    }

    private static void appendContainerTable(StringBuilder sb, List<ContainerEntry> rows) {
        sb.append("| Container | Image | Durum | Portlar |\n");
        sb.append("|---|---|---|---|\n");
        for (ContainerEntry c : rows) {
            String ports = isBlank(c.ports()) ? "-" : c.ports().trim();
            sb.append("| ").append(c.name().trim())
                    .append(" | ").append(c.image().trim())
                    .append(" | ").append(c.status().trim())
                    .append(" | ").append(ports)
                    .append(" |\n");
        }
    }

    private static List<String> collectInspectableStrings(LocalEnvInventorySnapshot s) {
        List<String> values = new ArrayList<>();
        addIfPresent(values, s.repositoryScope());
        addIfPresent(values, s.updatedAtDisplay());
        addIfPresent(values, s.sourceJob());
        addIfPresent(values, s.mcpToolkitVersion());
        for (ContainerEntry c : s.protectedContainers()) {
            addIfPresent(values, c.name());
            addIfPresent(values, c.image());
            addIfPresent(values, c.status());
            addIfPresent(values, c.ports());
        }
        for (ContainerEntry c : s.otherRunningContainers()) {
            addIfPresent(values, c.name());
            addIfPresent(values, c.image());
            addIfPresent(values, c.status());
            addIfPresent(values, c.ports());
        }
        for (McpProfileEntry p : s.mcpProfiles()) {
            addIfPresent(values, p.profileId());
            addIfPresent(values, p.displayName());
            values.addAll(p.servers());
        }
        for (McpClientConnection c : s.mcpClients()) {
            addIfPresent(values, c.clientName());
            values.addAll(c.registeredEntries());
        }
        DockerResourceSummary r = s.resourceSummary();
        addIfPresent(values, r.memoryLimitDisplay());
        addIfPresent(values, r.dockerEngineVersion());
        addIfPresent(values, r.platformDisplay());
        for (DiskUsageRow row : r.diskUsageRows()) {
            addIfPresent(values, row.type());
            addIfPresent(values, row.sizeDisplay());
            addIfPresent(values, row.reclaimableDisplay());
        }
        for (ToolVersionEntry t : s.installedTools()) {
            addIfPresent(values, t.toolName());
            addIfPresent(values, t.versionDisplay());
        }
        return values;
    }

    private static void addIfPresent(List<String> target, String value) {
        if (value != null) {
            target.add(value);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
