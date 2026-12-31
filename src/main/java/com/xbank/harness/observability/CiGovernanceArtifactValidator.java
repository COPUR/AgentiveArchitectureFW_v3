package com.xbank.harness.observability;

import com.xbank.harness.security.PiiMaskerFilter;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Automated CI governance validator for EAF-US-024 (XBF-16):
 * verifies Markdown relative links, PlantUML SVG/PNG render synchronization,
 * and anonymized DORA/token telemetry hygiene.
 */
@Component
public class CiGovernanceArtifactValidator {

    private static final Pattern MD_LINK_PATTERN =
            Pattern.compile("!?\\[[^\\]]*\\]\\(([^)\\s]+)(?:\\s+\"[^\"]*\")?\\)");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern HOST_PATH_PATTERN =
            Pattern.compile("(?:/(?:home|Users)/[^\\s'\"`)]+)|(?:~/[^\\s'\"`)]+)");
    private static final byte[] PNG_MAGIC = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    public record LinkCheckReport(int totalChecked, List<String> brokenLinks) {
        public LinkCheckReport {
            brokenLinks = List.copyOf(brokenLinks);
        }

        public boolean passed() {
            return brokenLinks.isEmpty();
        }
    }

    public record DiagramSyncReport(int totalDiagrams, List<String> issues) {
        public DiagramSyncReport {
            issues = List.copyOf(issues);
        }

        public boolean passed() {
            return issues.isEmpty();
        }
    }

    public record TelemetryGateReport(
            boolean passed,
            AnonymizedDoraTokenTelemetry.TelemetrySummary summary,
            List<String> sanitizedNotes,
            List<String> violations
    ) {
        public TelemetryGateReport {
            sanitizedNotes = List.copyOf(sanitizedNotes);
            violations = List.copyOf(violations);
        }
    }

    private final PiiMaskerFilter piiMaskerFilter;

    public CiGovernanceArtifactValidator() {
        this(new PiiMaskerFilter());
    }

    public CiGovernanceArtifactValidator(PiiMaskerFilter piiMaskerFilter) {
        this.piiMaskerFilter = piiMaskerFilter == null ? new PiiMaskerFilter() : piiMaskerFilter;
    }

    public LinkCheckReport validateMarkdownLinks(Path repoRoot) throws IOException {
        Path normalizedRoot = repoRoot.toAbsolutePath().normalize();
        int totalChecked = 0;
        List<String> broken = new ArrayList<>();

        List<Path> mdFiles;
        try (Stream<Path> walk = Files.walk(normalizedRoot)) {
            mdFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".md"))
                    .filter(p -> !isExcludedPath(normalizedRoot.relativize(p)))
                    .sorted()
                    .toList();
        }

        for (Path mdFile : mdFiles) {
            List<String> lines = Files.readAllLines(mdFile, StandardCharsets.UTF_8);
            boolean inFence = false;
            String relMd = normalizedRoot.relativize(mdFile).toString().replace('\\', '/');

            for (int idx = 0; idx < lines.size(); idx++) {
                String line = lines.get(idx);
                if (line.stripLeading().startsWith("```")) {
                    inFence = !inFence;
                    continue;
                }
                if (inFence) {
                    continue;
                }
                Matcher matcher = MD_LINK_PATTERN.matcher(line);
                while (matcher.find()) {
                    String rawTarget = matcher.group(1);
                    if (isExternalOrAnchor(rawTarget)) {
                        continue;
                    }
                    String bare = rawTarget.split("#", 2)[0];
                    if (bare.isBlank()) {
                        continue;
                    }
                    totalChecked++;
                    String decoded = URLDecoder.decode(bare, StandardCharsets.UTF_8);
                    Path resolved = mdFile.getParent().resolve(decoded).normalize();
                    if (!resolved.startsWith(normalizedRoot)) {
                        broken.add(relMd + ":" + (idx + 1) + " escapes repository root -> " + rawTarget);
                    } else if (!Files.exists(resolved)) {
                        broken.add(relMd + ":" + (idx + 1) + " missing target -> " + rawTarget);
                    }
                }
            }
        }
        return new LinkCheckReport(totalChecked, broken);
    }

    public DiagramSyncReport validatePlantUmlSync(Path diagramDir, Path checksumManifestPath) throws IOException {
        Path normalizedDir = diagramDir.toAbsolutePath().normalize();
        List<String> issues = new ArrayList<>();
        Map<String, String> expectedChecksums = loadChecksumManifest(checksumManifestPath, issues);

        List<Path> pumlFiles;
        try (Stream<Path> walk = Files.walk(normalizedDir)) {
            pumlFiles = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".puml"))
                    .sorted()
                    .toList();
        }

        for (Path puml : pumlFiles) {
            String fileName = puml.getFileName().toString();
            String stem = fileName.substring(0, fileName.length() - ".puml".length());
            Path svgPath = puml.resolveSibling(stem + ".svg");
            Path pngPath = puml.resolveSibling(stem + ".png");

            if (!Files.isRegularFile(svgPath)) {
                issues.add(stem + ".svg missing for " + fileName);
            } else {
                String svgContent = Files.readString(svgPath, StandardCharsets.UTF_8);
                if (!svgContent.contains("<svg")) {
                    issues.add(stem + ".svg invalid SVG content");
                }
            }

            if (!Files.isRegularFile(pngPath)) {
                issues.add(stem + ".png missing for " + fileName);
            } else {
                byte[] bytes = Files.readAllBytes(pngPath);
                if (!hasPngMagic(bytes)) {
                    issues.add(stem + ".png invalid PNG header");
                }
            }

            if (checksumManifestPath != null) {
                String expected = expectedChecksums.get(fileName);
                String actual = sha256Hex(Files.readAllBytes(puml));
                if (expected == null) {
                    issues.add(fileName + " missing from checksum manifest");
                } else if (!expected.equalsIgnoreCase(actual)) {
                    issues.add(fileName + " checksum mismatch (renders out of sync with .puml source)");
                }
            }
        }
        return new DiagramSyncReport(pumlFiles.size(), issues);
    }

    public TelemetryGateReport evaluateTelemetryArtifact(List<AnonymizedDoraTokenTelemetry.TelemetryEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("At least one TelemetryEntry is required for CI telemetry evaluation");
        }
        AnonymizedDoraTokenTelemetry aggregator = new AnonymizedDoraTokenTelemetry(piiMaskerFilter);
        for (AnonymizedDoraTokenTelemetry.TelemetryEntry entry : entries) {
            aggregator.record(entry);
        }
        AnonymizedDoraTokenTelemetry.TelemetrySummary summary = aggregator.summarize();
        List<String> notes = aggregator.sanitizedNotes();
        List<String> violations = new ArrayList<>();
        for (int i = 0; i < notes.size(); i++) {
            String note = notes.get(i);
            if (EMAIL_PATTERN.matcher(note).find()) {
                violations.add("entry[" + i + "] contains unmasked email address");
            }
            if (HOST_PATH_PATTERN.matcher(note).find()) {
                violations.add("entry[" + i + "] contains unmasked host path");
            }
        }
        return new TelemetryGateReport(violations.isEmpty(), summary, notes, violations);
    }

    private static boolean isExcludedPath(Path relativePath) {
        for (Path part : relativePath) {
            String name = part.toString();
            if (name.equals(".git") || name.equals("target") || name.equals("node_modules")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isExternalOrAnchor(String target) {
        String lower = target.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://")
                || lower.startsWith("https://")
                || lower.startsWith("mailto:")
                || lower.startsWith("#")
                || lower.startsWith("data:");
    }

    private static boolean hasPngMagic(byte[] bytes) {
        if (bytes.length < PNG_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < PNG_MAGIC.length; i++) {
            if (bytes[i] != PNG_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    private static Map<String, String> loadChecksumManifest(Path manifestPath, List<String> issues) throws IOException {
        if (manifestPath == null) {
            return Collections.emptyMap();
        }
        if (!Files.isRegularFile(manifestPath)) {
            issues.add("checksum manifest missing: " + manifestPath.getFileName());
            return Collections.emptyMap();
        }
        Map<String, String> map = new HashMap<>();
        for (String rawLine : Files.readAllLines(manifestPath, StandardCharsets.UTF_8)) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s+", 2);
            if (parts.length == 2) {
                map.put(parts[1].trim(), parts[0].trim());
            }
        }
        return map;
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
