package com.xbank.harness.core.harness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.observability.W3cTraceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Semaphore;

/**
 * Concrete implementation of LlmProvider using Java's built-in HttpClient.
 * Uses an OpenAI-compatible REST payload to remain provider-agnostic 
 * (can point to OpenAI, Local Ollama, vLLM, etc.) without heavy SDKs.
 */
@Component
public class RestLlmProvider implements LlmProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(RestLlmProvider.class);
    private static final int MAX_ERROR_BODY_CHARS = 500;

    private final String endpointUrl;
    private final String apiKey;
    private final String modelName;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final Duration requestTimeout;
    private final Semaphore requestBulkhead;

    @Autowired
    public RestLlmProvider(
            @Value("${llm.provider.url:}") String endpointUrl,
            @Value("${llm.provider.apiKey:}") String apiKey,
            @Value("${llm.provider.model:gpt-4}") String modelName,
            @Value("${llm.provider.connect-timeout-ms:2000}") long connectTimeoutMs,
            @Value("${llm.provider.request-timeout-ms:30000}") long requestTimeoutMs,
            @Value("${llm.provider.max-concurrent-requests:32}") int maxConcurrentRequests) {
        this.endpointUrl = endpointUrl;
        this.apiKey = apiKey;
        this.modelName = modelName;
        this.requestTimeout = Duration.ofMillis(safePositive(requestTimeoutMs, 30000));
        this.requestBulkhead = new Semaphore(Math.max(1, maxConcurrentRequests));
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(safePositive(connectTimeoutMs, 2000)))
                .version(HttpClient.Version.HTTP_3)
                .build();
        this.mapper = new ObjectMapper();
    }

    public RestLlmProvider(String endpointUrl, String apiKey, String modelName) {
        this(endpointUrl, apiKey, modelName, 2000, 30000, 32);
    }

    @Override
    public ModelResponse invoke(String systemPrompt, String userPrompt, List<ToolDefinition> tools) {
        return invoke(systemPrompt, userPrompt, tools,
                LlmModelProfile.legacyDefault(endpointUrl, apiKey, modelName));
    }

    @Override
    public ModelResponse invoke(String systemPrompt, String userPrompt, List<ToolDefinition> tools, LlmModelProfile modelProfile) {
        return invoke(systemPrompt, userPrompt, tools, modelProfile, null);
    }

    @Override
    public ModelResponse invoke(String systemPrompt, String userPrompt, List<ToolDefinition> tools,
                                LlmModelProfile modelProfile, W3cTraceContext traceContext) {
        try {
            String effectiveEndpointUrl = firstNonBlank(modelProfile == null ? null : modelProfile.getEndpointUrl(), endpointUrl);
            String effectiveApiKey = firstNonBlank(modelProfile == null ? null : modelProfile.getApiKey(), apiKey);
            String effectiveModelName = firstNonBlank(modelProfile == null ? null : modelProfile.getModelName(), modelName);

            if (effectiveEndpointUrl == null || effectiveEndpointUrl.isBlank()) {
                return new ModelResponse(false, null, null, "LLM provider URL is not configured");
            }
            if (effectiveApiKey == null || effectiveApiKey.isBlank()) {
                return new ModelResponse(false, null, null, "LLM provider API key is not configured");
            }
            if (!requestBulkhead.tryAcquire()) {
                return new ModelResponse(false, null, null, "LLM provider bulkhead is saturated");
            }

            try {
                ObjectNode payload = mapper.createObjectNode();
                payload.put("model", effectiveModelName);

                ArrayNode messages = payload.putArray("messages");

                ObjectNode systemMsg = mapper.createObjectNode();
                systemMsg.put("role", "system");
                systemMsg.put("content", systemPrompt);
                messages.add(systemMsg);

                ObjectNode userMsg = mapper.createObjectNode();
                userMsg.put("role", "user");
                userMsg.put("content", userPrompt);
                messages.add(userMsg);

                if (tools != null && !tools.isEmpty()) {
                    ArrayNode toolsArray = payload.putArray("tools");
                    for (ToolDefinition tool : tools) {
                        ObjectNode toolNode = mapper.createObjectNode();
                        toolNode.put("type", "function");
                        ObjectNode funcNode = mapper.createObjectNode();
                        funcNode.put("name", tool.getName());
                        funcNode.put("description", tool.getDescription());
                        funcNode.set("parameters", mapper.readTree(tool.getInputSchema()));
                        toolNode.set("function", funcNode);
                        toolsArray.add(toolNode);
                    }
                }

                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(URI.create(effectiveEndpointUrl))
                        .timeout(requestTimeout)
                        .version(HttpClient.Version.HTTP_3)
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + effectiveApiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)));
                applyTraceHeaders(requestBuilder, traceContext);
                HttpRequest request = requestBuilder.build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    LOGGER.warn("LLM provider returned non-success status: status={} profile={}",
                            response.statusCode(),
                            modelProfile == null ? "legacy" : modelProfile.getProfileId());
                    return new ModelResponse(false, null, null, "API Error: " + safeErrorBody(response.body()));
                }

                JsonNode responseJson = mapper.readTree(response.body());
                JsonNode messageNode = responseJson.path("choices").path(0).path("message");

                if (messageNode.has("tool_calls")) {
                    JsonNode toolCall = messageNode.path("tool_calls").get(0);
                    String toolName = toolCall.path("function").path("name").asText();
                    String argsString = toolCall.path("function").path("arguments").asText();
                    return new ModelResponse(true, toolName, mapper.readTree(argsString), null);
                }
                return new ModelResponse(false, null, null, messageNode.path("content").asText());
            } finally {
                requestBulkhead.release();
            }

        } catch (HttpTimeoutException e) {
            return new ModelResponse(false, null, null, "LLM provider request timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new ModelResponse(false, null, null, "LLM provider invocation interrupted");
        } catch (Exception e) {
            return new ModelResponse(false, null, null, "Internal Error during LLM invocation: " + e.getMessage());
        }
    }

    private String firstNonBlank(String preferred, String fallback) {
        if (preferred != null && !preferred.isBlank()) {
            return preferred;
        }
        return fallback;
    }

    private long safePositive(long value, long fallback) {
        return value > 0 ? value : fallback;
    }

    private String safeErrorBody(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        if (body.length() <= MAX_ERROR_BODY_CHARS) {
            return body;
        }
        return body.substring(0, MAX_ERROR_BODY_CHARS) + "...";
    }

    private void applyTraceHeaders(HttpRequest.Builder requestBuilder, W3cTraceContext traceContext) {
        if (traceContext == null) {
            return;
        }
        requestBuilder.header(W3cTraceContext.TRACEPARENT_HEADER, traceContext.traceparent());
        if (traceContext.tracestate() == null || traceContext.tracestate().isBlank()) {
            return;
        }
        requestBuilder.header(W3cTraceContext.TRACESTATE_HEADER, traceContext.tracestate());
    }
}
