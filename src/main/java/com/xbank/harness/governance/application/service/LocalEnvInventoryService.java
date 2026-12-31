package com.xbank.harness.governance.application.service;

import com.xbank.harness.governance.application.port.in.LocalEnvInventoryUseCase;
import com.xbank.harness.governance.domain.DockerRequestDecision;
import com.xbank.harness.governance.domain.LocalEnvInventoryPolicy;
import com.xbank.harness.governance.domain.LocalEnvInventoryPublication;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Hexagonal application service implementing {@link LocalEnvInventoryUseCase} with
 * Twelve-Factor configuration, fail-closed validation, and idempotent atomic persistence.
 */
@Service
public class LocalEnvInventoryService implements LocalEnvInventoryUseCase {

    private final Path storageDirectory;
    private final String defaultRepositoryScope;
    private final LocalEnvInventoryPolicy policy;
    private final Map<String, String> digestByScope = new ConcurrentHashMap<>();
    private final Map<String, String> markdownByScope = new ConcurrentHashMap<>();
    private final AtomicInteger publications = new AtomicInteger();

    @Autowired
    public LocalEnvInventoryService(
            @Value("${governance.local-env.storage-dir:target/local-env-inventory}") String storageDir,
            @Value("${governance.local-env.default-scope:all}") String defaultRepositoryScope,
            @Value("${governance.local-env.require-healthy-kaneo:true}") boolean requireHealthyKaneo,
            @Value("${governance.local-env.max-docker-req-commands:5}") int maxDockerReqCommands
    ) {
        this(Path.of(storageDir), defaultRepositoryScope, requireHealthyKaneo, maxDockerReqCommands);
    }

    public LocalEnvInventoryService(Path storageDirectory, String defaultRepositoryScope, boolean requireHealthyKaneo) {
        this(storageDirectory, defaultRepositoryScope, requireHealthyKaneo, 5);
    }

    public LocalEnvInventoryService(
            Path storageDirectory,
            String defaultRepositoryScope,
            boolean requireHealthyKaneo,
            int maxDockerReqCommands
    ) {
        this.storageDirectory = Objects.requireNonNull(storageDirectory, "storageDirectory must not be null");
        this.defaultRepositoryScope = (defaultRepositoryScope == null || defaultRepositoryScope.isBlank())
                ? "all"
                : defaultRepositoryScope.trim();
        this.policy = new LocalEnvInventoryPolicy(maxDockerReqCommands, requireHealthyKaneo);
    }

    @Override
    public synchronized LocalEnvInventoryPublication publishSnapshot(LocalEnvInventorySnapshot snapshot) {
        LocalEnvInventoryPublication validated = policy.validateAndRender(snapshot);
        if (!validated.accepted()) {
            return validated;
        }

        String scopeKey = normalizeScopeKey(snapshot.repositoryScope());
        String existingDigest = digestByScope.get(scopeKey);
        if (validated.sha256Hex().equals(existingDigest)) {
            return LocalEnvInventoryPublication.idempotentNoOp(validated.sha256Hex(), validated.renderedMarkdown());
        }

        writeAtomically(scopeKey, validated.renderedMarkdown());
        digestByScope.put(scopeKey, validated.sha256Hex());
        markdownByScope.put(scopeKey, validated.renderedMarkdown());
        publications.incrementAndGet();
        return validated;
    }

    @Override
    public Optional<String> latestRenderedMarkdown(String repositoryScope) {
        String scopeKey = normalizeScopeKey(repositoryScope);
        return Optional.ofNullable(markdownByScope.get(scopeKey));
    }

    @Override
    public int publicationCount() {
        return publications.get();
    }

    @Override
    public DockerRequestDecision evaluateDockerRequest(String requestHeader, String requestBody) {
        return policy.evaluateDockerRequest(requestHeader, requestBody);
    }

    private void writeAtomically(String scopeKey, String markdown) {
        try {
            Files.createDirectories(storageDirectory);
            Path target = storageDirectory.resolve("local-env-inventory-" + scopeKey + ".md");
            Path tmp = storageDirectory.resolve("local-env-inventory-" + scopeKey + ".md.tmp");
            Files.writeString(tmp, markdown, StandardCharsets.UTF_8);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to persist local environment inventory snapshot", e);
        }
    }

    private String normalizeScopeKey(String rawScope) {
        String candidate = (rawScope == null || rawScope.isBlank()) ? defaultRepositoryScope : rawScope.trim();
        return candidate.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
    }
}
