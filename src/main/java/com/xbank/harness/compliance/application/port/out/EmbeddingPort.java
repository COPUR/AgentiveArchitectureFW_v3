package com.xbank.harness.compliance.application.port.out;

import com.xbank.harness.compliance.domain.EmbeddingVector;

/**
 * Hexagonal outbound port for generating 1536-dimensional embeddings for pgvector compliance queries.
 */
public interface EmbeddingPort {

    EmbeddingVector embed(String inputText);
}
