package com.xbank.harness.integration.adapter.out.mock;

import com.xbank.harness.integration.application.port.out.TraceabilityPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Deterministic, idempotent local/test mock adapter for {@link TraceabilityPort} (Jama).
 */
@Component
@Profile({"local", "test"})
public class LocalMockTraceabilityAdapter implements TraceabilityPort {

    private final Set<String> recordedLinks = ConcurrentHashMap.newKeySet();

    @Override
    public String linkRequirementTrace(String requirementId, String artifactRef) {
        if (requirementId == null || requirementId.isBlank()) {
            throw new IllegalArgumentException("requirementId must not be blank");
        }
        if (artifactRef == null || artifactRef.isBlank()) {
            throw new IllegalArgumentException("artifactRef must not be blank");
        }
        String linkKey = requirementId.trim() + " -> " + artifactRef.trim();
        recordedLinks.add(linkKey);
        return "JAMA_TRACE_LINKED: " + linkKey;
    }

    public int recordedLinkCount() {
        return recordedLinks.size();
    }
}
