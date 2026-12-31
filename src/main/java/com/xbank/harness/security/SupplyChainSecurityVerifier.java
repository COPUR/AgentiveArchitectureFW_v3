package com.xbank.harness.security;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Supply-chain and dependency feature-adoption verifier for XBF-29.
 *
 * <p>Fails closed on vulnerable Maven versions ({@code owasp-java-html-sanitizer < 20260101.1},
 * {@code jasperreports < 7.0.7}), unpinned GitHub Actions {@code uses:} references,
 * unpinned {@code Dockerfile} {@code ARG}/{@code FROM} base images, or missing
 * dependency feature-adoption records.
 */
@Component
public class SupplyChainSecurityVerifier {

    private static final String MIN_OWASP_SANITIZER_VERSION = "20260101.1";
    private static final String MIN_JASPERREPORTS_VERSION = "7.0.7";
    private static final String ADOPTION_DOC_REL = "docs/security/xbf-29-dependency-adoption-and-supply-chain.md";

    private static final Pattern DEPENDENCY_BLOCK_PATTERN = Pattern.compile(
            "<dependency>\\s*<groupId>([^<]+)</groupId>\\s*<artifactId>([^<]+)</artifactId>\\s*<version>([^<]+)</version>",
            Pattern.DOTALL);
    private static final Pattern USES_LINE_PATTERN = Pattern.compile("^\\s*(?:-\\s*)?uses:\\s*([^#\\s]+)");
    private static final Pattern SHA_PINNED_ACTION_PATTERN = Pattern.compile("^[^@\\s]+@[0-9a-f]{40}$");
    private static final Pattern ARG_LINE_PATTERN = Pattern.compile("^\\s*ARG\\s+([A-Za-z_][A-Za-z0-9_]*)(?:=(.*))?\\s*$");
    private static final Pattern FROM_LINE_PATTERN = Pattern.compile(
            "^\\s*FROM\\s+(?:--[A-Za-z0-9_-]+=[^\\s]+\\s+)*([^\\s#]+)(?:\\s+AS\\s+([A-Za-z0-9._-]+))?\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern IMAGE_DIGEST_PATTERN = Pattern.compile("^[^\\s@]+@sha256:[0-9a-f]{64}$");
    private static final Pattern VAR_REF_PATTERN = Pattern.compile("^\\$\\{([A-Za-z_][A-Za-z0-9_]*)\\}$|^\\$([A-Za-z_][A-Za-z0-9_]*)$");

    private static final List<String> REQUIRED_ADOPTION_TOKENS = List.of(
            "CVE-2025-66021",
            "CVE-2025-10492",
            "CVE-2026-6009",
            "CVE-2026-24400",
            "deserialization class filter",
            "20260101.1",
            "7.0.7",
            "3.27.7"
    );

    public record AuditReport(
            boolean passed,
            Map<String, String> resolvedVersions,
            List<String> violations
    ) {
        public AuditReport {
            resolvedVersions = Collections.unmodifiableMap(new LinkedHashMap<>(resolvedVersions));
            violations = Collections.unmodifiableList(new ArrayList<>(violations));
        }
    }

    public AuditReport verifyRepository(Path repoRoot) throws IOException {
        Objects.requireNonNull(repoRoot, "repoRoot cannot be null.");

        List<String> violations = new ArrayList<>();
        Map<String, String> versions = new LinkedHashMap<>();

        checkPomDependencies(repoRoot.resolve("pom.xml"), versions, violations);
        checkWorkflowActions(repoRoot.resolve(".github/workflows"), violations);
        checkDockerfileDigests(repoRoot.resolve("Dockerfile"), violations);
        checkAdoptionDocument(repoRoot.resolve(ADOPTION_DOC_REL), violations);

        return new AuditReport(violations.isEmpty(), versions, violations);
    }

    private void checkPomDependencies(Path pomPath, Map<String, String> versions, List<String> violations) throws IOException {
        if (!Files.isRegularFile(pomPath)) {
            violations.add("pom.xml: file not found");
            return;
        }
        String xml = Files.readString(pomPath, StandardCharsets.UTF_8);
        Matcher matcher = DEPENDENCY_BLOCK_PATTERN.matcher(xml);
        while (matcher.find()) {
            String artifactId = matcher.group(2).trim();
            String version = matcher.group(3).trim();
            if ("owasp-java-html-sanitizer".equals(artifactId) || "jasperreports".equals(artifactId)) {
                versions.put(artifactId, version);
            }
        }

        String owaspVer = versions.get("owasp-java-html-sanitizer");
        if (owaspVer == null || compareNumericSegments(owaspVer, MIN_OWASP_SANITIZER_VERSION) < 0) {
            violations.add("pom.xml: owasp-java-html-sanitizer must be >= "
                    + MIN_OWASP_SANITIZER_VERSION + " (found: " + owaspVer + ")");
        }

        String jasperVer = versions.get("jasperreports");
        if (jasperVer == null || compareNumericSegments(jasperVer, MIN_JASPERREPORTS_VERSION) < 0) {
            violations.add("pom.xml: jasperreports must be >= "
                    + MIN_JASPERREPORTS_VERSION + " (found: " + jasperVer + ")");
        }
    }

    private void checkWorkflowActions(Path workflowsDir, List<String> violations) throws IOException {
        if (!Files.isDirectory(workflowsDir)) {
            violations.add(".github/workflows: directory not found");
            return;
        }
        List<Path> ymlFiles;
        try (Stream<Path> stream = Files.list(workflowsDir)) {
            ymlFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                        return n.endsWith(".yml") || n.endsWith(".yaml");
                    })
                    .sorted()
                    .toList();
        }
        if (ymlFiles.isEmpty()) {
            violations.add(".github/workflows: no workflow files found");
            return;
        }
        for (Path wf : ymlFiles) {
            List<String> lines = Files.readAllLines(wf, StandardCharsets.UTF_8);
            for (int i = 0; i < lines.size(); i++) {
                Matcher m = USES_LINE_PATTERN.matcher(lines.get(i));
                if (m.find()) {
                    String actionRef = m.group(1).trim().replaceAll("^['\"]|['\"]$", "");
                    if (!actionRef.startsWith("./") && !SHA_PINNED_ACTION_PATTERN.matcher(actionRef).matches()) {
                        violations.add(wf.getFileName() + ":" + (i + 1)
                                + ": unpinned GitHub Action '" + actionRef + "' (expected <owner>/<repo>@<40-hex-sha>)");
                    }
                }
            }
        }
    }

    private void checkDockerfileDigests(Path dockerfilePath, List<String> violations) throws IOException {
        if (!Files.isRegularFile(dockerfilePath)) {
            violations.add("Dockerfile: file not found");
            return;
        }
        List<String> lines = Files.readAllLines(dockerfilePath, StandardCharsets.UTF_8);
        Map<String, String> args = new LinkedHashMap<>();
        Set<String> stageAliases = new LinkedHashSet<>();

        for (int i = 0; i < lines.size(); i++) {
            String trimmed = lines.get(i).trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            Matcher argM = ARG_LINE_PATTERN.matcher(trimmed);
            if (argM.matches()) {
                String argName = argM.group(1);
                String argVal = argM.group(2) == null ? "" : argM.group(2).trim().replaceAll("^['\"]|['\"]$", "");
                args.put(argName, argVal);
                continue;
            }
            Matcher fromM = FROM_LINE_PATTERN.matcher(trimmed);
            if (fromM.matches()) {
                String rawRef = fromM.group(1).trim();
                String alias = fromM.group(2);
                Matcher varM = VAR_REF_PATTERN.matcher(rawRef);
                if (varM.matches()) {
                    String varName = varM.group(1) != null ? varM.group(1) : varM.group(2);
                    String resolved = args.getOrDefault(varName, "");
                    if (!IMAGE_DIGEST_PATTERN.matcher(resolved).matches()) {
                        violations.add("Dockerfile:" + (i + 1) + ": ARG " + varName
                                + " used in FROM must carry a default @sha256:<64-hex> digest (got '" + resolved + "')");
                    }
                } else if (!"scratch".equalsIgnoreCase(rawRef)
                        && !stageAliases.contains(rawRef)
                        && !IMAGE_DIGEST_PATTERN.matcher(rawRef).matches()) {
                    violations.add("Dockerfile:" + (i + 1) + ": unpinned base image '"
                            + rawRef + "' (expected <image>:<tag>@sha256:<64-hex>)");
                }
                if (alias != null && !alias.isBlank()) {
                    stageAliases.add(alias.trim());
                }
            }
        }
    }

    private void checkAdoptionDocument(Path docPath, List<String> violations) throws IOException {
        if (!Files.isRegularFile(docPath)) {
            violations.add(ADOPTION_DOC_REL + ": missing dependency feature-adoption record");
            return;
        }
        String text = Files.readString(docPath, StandardCharsets.UTF_8);
        for (String required : REQUIRED_ADOPTION_TOKENS) {
            if (!text.contains(required)) {
                violations.add(ADOPTION_DOC_REL + ": missing required feature-adoption topic '" + required + "'");
            }
        }
    }

    static int compareNumericSegments(String left, String right) {
        String[] a = left.split("[^0-9]+");
        String[] b = right.split("[^0-9]+");
        int len = Math.max(a.length, b.length);
        for (int i = 0; i < len; i++) {
            long av = (i < a.length && !a[i].isEmpty()) ? Long.parseLong(a[i]) : 0L;
            long bv = (i < b.length && !b[i].isEmpty()) ? Long.parseLong(b[i]) : 0L;
            if (av != bv) {
                return Long.compare(av, bv);
            }
        }
        return 0;
    }
}
