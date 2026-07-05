package com.xbank.harness.core.harness;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RestLlmProviderTest {

    @Test
    void failsFastWhenProviderUrlIsMissing() {
        RestLlmProvider provider = new RestLlmProvider("", "configured-key", "test-model");

        LlmProvider.ModelResponse response = provider.invoke("system", "user", List.of());

        assertEquals("LLM provider URL is not configured", response.textContent);
    }

    @Test
    void failsFastWhenApiKeyIsMissing() {
        RestLlmProvider provider = new RestLlmProvider("http://localhost:1/chat/completions", "", "test-model");

        LlmProvider.ModelResponse response = provider.invoke("system", "user", List.of());

        assertEquals("LLM provider API key is not configured", response.textContent);
    }

    @Test
    void timesOutWhenProviderDoesNotRespondWithinRequestBudget() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        server.createContext("/chat/completions", exchange -> {
            try {
                Thread.sleep(500);
                exchange.sendResponseHeaders(200, 0);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.setExecutor(executor);
        server.start();
        try {
            String endpoint = "http://localhost:" + server.getAddress().getPort() + "/chat/completions";
            RestLlmProvider provider = new RestLlmProvider(endpoint, "configured-key", "test-model", 100, 50, 1);

            LlmProvider.ModelResponse response = provider.invoke("system", "user", List.of());

            assertEquals("LLM provider request timed out", response.textContent);
        } finally {
            server.stop(0);
            executor.shutdownNow();
        }
    }
}
