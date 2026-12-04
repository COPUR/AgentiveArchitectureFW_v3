package com.xbank.harness.core.harness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestLlmProviderTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void failsFastWhenProviderUrlIsMissing() {
        RestLlmProvider provider = new RestLlmProvider("", "local-test-value", "test-model");

        LlmProvider.ModelResponse response = provider.invoke("system", "user", List.of());

        assertFalse(response.isToolCall);
        assertEquals("LLM provider URL is not configured", response.textContent);
    }

    @Test
    void failsFastWhenApiKeyIsMissing() {
        RestLlmProvider provider = new RestLlmProvider("http://localhost:1/chat/completions", "  ", "test-model");

        LlmProvider.ModelResponse response = provider.invoke("system", "user", List.of());

        assertFalse(response.isToolCall);
        assertEquals("LLM provider API key is not configured", response.textContent);
    }

    @Test
    void invokesEndpointWithToolsAndParsesTextResponse() throws Exception {
        AtomicReference<String> capturedAuth = new AtomicReference<>();
        AtomicReference<JsonNode> capturedBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] reqBytes = exchange.getRequestBody().readAllBytes();
            capturedBody.set(MAPPER.readTree(reqBytes));
            byte[] resp = "{\"choices\":[{\"message\":{\"content\":\"Architecture approved\"}}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions";
            RestLlmProvider provider = new RestLlmProvider(url, "local-test-value", "gpt-4o");
            ToolDefinition tool = new ToolDefinition() {
                @Override
                public String getName() {
                    return "lookup_domain";
                }

                @Override
                public String getDescription() {
                    return "Looks up a BIAN domain";
                }

                @Override
                public String getInputSchema() {
                    return "{\"type\":\"object\",\"properties\":{\"domain\":{\"type\":\"string\"}}}";
                }

                @Override
                public String execute(JsonNode input) {
                    return "ok";
                }
            };

            LlmProvider.ModelResponse response = provider.invoke("sys-msg", "usr-msg", List.of(tool));

            assertFalse(response.isToolCall);
            assertNull(response.toolName);
            assertEquals("Architecture approved", response.textContent);
            assertEquals("Bearer local-test-value", capturedAuth.get());
            assertEquals("gpt-4o", capturedBody.get().path("model").asText());
            assertEquals("lookup_domain", capturedBody.get().path("tools").get(0).path("function").path("name").asText());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void parsesToolCallResponsePayload() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] resp = ("{\"choices\":[{\"message\":{\"tool_calls\":[{\"function\":"
                    + "{\"name\":\"create_jira_ticket\",\"arguments\":\"{\\\"title\\\":\\\"CAB-1\\\"}\"}}]}}]}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions";
            RestLlmProvider provider = new RestLlmProvider(url, "local-test-value", "gpt-4");

            LlmProvider.ModelResponse response = provider.invoke("sys", "usr", List.of());

            assertTrue(response.isToolCall);
            assertEquals("create_jira_ticket", response.toolName);
            assertEquals("CAB-1", response.toolArguments.path("title").asText());
            assertNull(response.textContent);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void returnsApiErrorOnNon200StatusAndInternalErrorOnInvalidUri() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] resp = "rate limit exceeded".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions";
            RestLlmProvider provider = new RestLlmProvider(url, "local-test-value", "gpt-4");

            LlmProvider.ModelResponse apiError = provider.invoke("sys", "usr", List.of());
            assertFalse(apiError.isToolCall);
            assertEquals("API Error: rate limit exceeded", apiError.textContent);

            RestLlmProvider badUriProvider = new RestLlmProvider("not a valid uri", "local-test-value", "gpt-4");
            LlmProvider.ModelResponse internalError = badUriProvider.invoke("sys", "usr", List.of());
            assertFalse(internalError.isToolCall);
            assertTrue(internalError.textContent.startsWith("Internal Error during LLM invocation:"));
        } finally {
            server.stop(0);
        }
    }
}
