package com.xbank.harness.core.memory;

import com.xbank.harness.security.PiiMaskerFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.nio.charset.StandardCharsets;

/**
 * Implementation of MemoryManager providing Persistent Storage.
 * Uses a dedicated directory that persists across agent restarts.
 */
@Component
public class PersistentMemoryManager implements MemoryManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(PersistentMemoryManager.class);

    private final Path memoryDir;
    private final PiiMaskerFilter piiMaskerFilter;
    private final MemoryTrustScorer trustScorer;

    public PersistentMemoryManager() {
        this(Paths.get("data", "agent-memory"), new PiiMaskerFilter(), new MemoryTrustScorer());
    }

    @Autowired
    public PersistentMemoryManager(PiiMaskerFilter piiMaskerFilter, MemoryTrustScorer trustScorer) {
        this(Paths.get("data", "agent-memory"), piiMaskerFilter, trustScorer);
    }

    public PersistentMemoryManager(Path memoryDir) {
        this(memoryDir, new PiiMaskerFilter(), new MemoryTrustScorer());
    }

    public PersistentMemoryManager(Path memoryDir, PiiMaskerFilter piiMaskerFilter) {
        this(memoryDir, piiMaskerFilter, new MemoryTrustScorer());
    }

    public PersistentMemoryManager(
            Path memoryDir,
            PiiMaskerFilter piiMaskerFilter,
            MemoryTrustScorer trustScorer) {
        this.memoryDir = memoryDir.toAbsolutePath().normalize();
        this.piiMaskerFilter = piiMaskerFilter;
        this.trustScorer = trustScorer;
        try {
            if (!Files.exists(this.memoryDir)) {
                Files.createDirectories(this.memoryDir);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize Persistent Memory directory", e);
        }
    }

    @Override
    public String loadContext(String sessionId) {
        Path sessionFile = resolveSessionFile(sessionId);
        if (Files.exists(sessionFile)) {
            try {
                return piiMaskerFilter.mask(Files.readString(sessionFile));
            } catch (IOException e) {
                LOGGER.warn("Failed to read memory for sessionFile={}", sessionFile.getFileName(), e);
            }
        }
        return "";
    }

    @Override
    public void saveContext(String sessionId, String context) {
        Path sessionFile = resolveSessionFile(sessionId);
        try {
            MemoryTrustScorer.TrustDecision trustDecision = trustScorer.evaluate(context);
            String filteredContext = piiMaskerFilter.mask(context);
            String persistedContext = trustDecision.allowed()
                    ? filteredContext
                    : blockedMemoryWrite(trustDecision);
            Files.writeString(sessionFile, persistedContext);
        } catch (IOException e) {
            LOGGER.warn("Failed to write memory for sessionFile={}", sessionFile.getFileName(), e);
        }
    }

    private Path resolveSessionFile(String sessionId) {
        Path sessionFile = memoryDir.resolve(safeSessionId(sessionId) + ".txt").normalize();
        if (!sessionFile.startsWith(memoryDir)) {
            throw new IllegalArgumentException("Session ID resolves outside the memory directory");
        }
        return sessionFile;
    }

    private String safeSessionId(String sessionId) {
        String raw = sessionId == null ? "" : sessionId.trim();
        if (raw.isBlank()) {
            raw = "anonymous-session";
        }

        String cleaned = raw.replaceAll("[^A-Za-z0-9._-]", "_")
                .replaceAll("\\.{2,}", "_");
        if (cleaned.isBlank() || ".".equals(cleaned)) {
            cleaned = "session";
        }

        String hash = shortHash(raw);
        if (!cleaned.equals(raw)) {
            cleaned = cleaned + "-" + hash;
        }
        if (cleaned.length() > 96) {
            cleaned = cleaned.substring(0, 83) + "-" + hash;
        }
        return cleaned;
    }

    private String shortHash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required for memory session IDs", e);
        }
    }

    private String blockedMemoryWrite(MemoryTrustScorer.TrustDecision trustDecision) {
        return "[MEMORY_WRITE_BLOCKED]"
                + "\nscore=" + trustDecision.score()
                + "\nreasons=" + String.join(",", trustDecision.reasons());
    }
}
