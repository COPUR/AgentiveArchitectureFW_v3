package com.xbank.harness.core.memory;

import com.xbank.harness.security.PiiMaskerFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Implementation of MemoryManager providing Persistent Storage encrypted at rest with AES-256-GCM.
 * Uses a dedicated directory that persists across agent restarts.
 */
@Component
public class PersistentMemoryManager implements MemoryManager {

    private final Path memoryDir;
    private final PiiMaskerFilter piiMaskerFilter;
    private final MemoryTrustScorer trustScorer;
    private final MemoryEncryptionCodec encryptionCodec;

    public PersistentMemoryManager() {
        this(Paths.get("data", "agent-memory"), new PiiMaskerFilter(), new MemoryTrustScorer(), new MemoryEncryptionCodec());
    }

    @Autowired
    public PersistentMemoryManager(
            PiiMaskerFilter piiMaskerFilter,
            MemoryTrustScorer trustScorer,
            MemoryEncryptionCodec encryptionCodec) {
        this(Paths.get("data", "agent-memory"), piiMaskerFilter, trustScorer, encryptionCodec);
    }

    public PersistentMemoryManager(Path memoryDir) {
        this(memoryDir, new PiiMaskerFilter(), new MemoryTrustScorer(), new MemoryEncryptionCodec());
    }

    public PersistentMemoryManager(Path memoryDir, PiiMaskerFilter piiMaskerFilter) {
        this(memoryDir, piiMaskerFilter, new MemoryTrustScorer(), new MemoryEncryptionCodec());
    }

    public PersistentMemoryManager(
            Path memoryDir,
            PiiMaskerFilter piiMaskerFilter,
            MemoryTrustScorer trustScorer) {
        this(memoryDir, piiMaskerFilter, trustScorer, new MemoryEncryptionCodec());
    }

    public PersistentMemoryManager(
            Path memoryDir,
            PiiMaskerFilter piiMaskerFilter,
            MemoryTrustScorer trustScorer,
            MemoryEncryptionCodec encryptionCodec) {
        this.memoryDir = memoryDir.toAbsolutePath().normalize();
        this.piiMaskerFilter = piiMaskerFilter;
        this.trustScorer = trustScorer;
        this.encryptionCodec = encryptionCodec;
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
        if (!Files.exists(sessionFile)) {
            return "";
        }
        String rawPayload;
        try {
            rawPayload = Files.readString(sessionFile, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read memory for session file: " + sessionFile.getFileName(), e);
        }
        String decrypted = encryptionCodec.decrypt(rawPayload);
        return piiMaskerFilter.mask(decrypted);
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
            String encryptedPayload = encryptionCodec.encrypt(persistedContext);
            Files.writeString(sessionFile, encryptedPayload, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write memory for session file: " + sessionFile.getFileName(), e);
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
