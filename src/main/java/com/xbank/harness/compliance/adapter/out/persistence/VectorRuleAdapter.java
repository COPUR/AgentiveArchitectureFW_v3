package com.xbank.harness.compliance.adapter.out.persistence;

import com.xbank.harness.compliance.adapter.out.embedding.LocalDeterministicEmbeddingAdapter;
import com.xbank.harness.compliance.application.port.out.EmbeddingPort;
import com.xbank.harness.compliance.domain.EmbeddingVector;
import com.xbank.harness.compliance.domain.RegulatoryRuleMatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class VectorRuleAdapter {

    private static final int DEFAULT_MAX_RESULTS = 3;

    private final RegulatoryRuleRepository repository;
    private final EmbeddingPort embeddingPort;

    @Autowired
    public VectorRuleAdapter(RegulatoryRuleRepository repository, EmbeddingPort embeddingPort) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null.");
        this.embeddingPort = embeddingPort != null ? embeddingPort : new LocalDeterministicEmbeddingAdapter();
    }

    /**
     * Backward-compatible constructor for unit tests wiring only {@link RegulatoryRuleRepository}.
     */
    public VectorRuleAdapter(RegulatoryRuleRepository repository) {
        this(repository, new LocalDeterministicEmbeddingAdapter());
    }

    public List<String> retrieveRelevantRules(String schemaContext) {
        return retrieveRelevantRuleMatches(schemaContext, DEFAULT_MAX_RESULTS).stream()
                .map(RegulatoryRuleMatch::ruleCode)
                .toList();
    }

    public List<RegulatoryRuleMatch> retrieveRelevantRuleMatches(String schemaContext, int maxResults) {
        if (schemaContext == null || schemaContext.isBlank()) {
            throw new IllegalArgumentException("schemaContext must not be blank.");
        }
        if (maxResults <= 0) {
            throw new IllegalArgumentException("maxResults must be positive.");
        }
        EmbeddingVector vector = embeddingPort.embed(schemaContext);
        List<RegulatoryRuleEntity> entities = repository.findSimilarRules(vector.toPgVectorLiteral(), maxResults);
        return entities.stream()
                .map(entity -> new RegulatoryRuleMatch(
                        entity.getRuleCode(),
                        entity.getFramework(),
                        entity.getSeverity(),
                        entity.getDescription()))
                .toList();
    }
}
