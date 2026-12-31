package com.xbank.harness.compliance.adapter.out.embedding;

import com.xbank.harness.compliance.application.port.out.EmbeddingPort;
import com.xbank.harness.compliance.domain.EmbeddingVector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Production outbound embedding adapter active under all non-local/non-test profiles.
 * Fails closed when endpoint URL or API key is unconfigured.
 */
@Component
@Profile("!local & !test")
public class RestEmbeddingAdapter implements EmbeddingPort {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final RestClient restClient;

    public RestEmbeddingAdapter(
            @Value("${llm.provider.url:}") String baseUrl,
            @Value("${llm.provider.apiKey:}") String apiKey,
            @Value("${llm.provider.embedding-model:text-embedding-3-small}") String model
    ) {
        this(baseUrl, apiKey, model, RestClient.builder().build());
    }

    public RestEmbeddingAdapter(String baseUrl, String apiKey, String model, RestClient restClient) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = (model == null || model.isBlank()) ? "text-embedding-3-small" : model.trim();
        this.restClient = restClient;
    }

    @Override
    @SuppressWarnings("unchecked")
    public EmbeddingVector embed(String inputText) {
        if (inputText == null || inputText.isBlank()) {
            throw new IllegalArgumentException("inputText must not be blank.");
        }
        if (baseUrl.isBlank() || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Production RestEmbeddingAdapter requires configured llm.provider.url and llm.provider.apiKey.");
        }
        String endpoint = baseUrl.endsWith("/") ? baseUrl + "embeddings" : baseUrl + "/embeddings";
        Map<String, Object> response = restClient.post()
                .uri(endpoint)
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("model", model, "input", inputText))
                .retrieve()
                .body(Map.class);
        if (response == null || !(response.get("data") instanceof List<?> data) || data.isEmpty()) {
            throw new IllegalStateException("Embedding provider returned an empty response.");
        }
        Object first = data.get(0);
        if (!(first instanceof Map<?, ?> item) || !(item.get("embedding") instanceof List<?> rawList)) {
            throw new IllegalStateException("Embedding provider response missing data[0].embedding array.");
        }
        float[] vec = new float[rawList.size()];
        for (int i = 0; i < rawList.size(); i++) {
            vec[i] = ((Number) rawList.get(i)).floatValue();
        }
        return new EmbeddingVector(vec);
    }
}
