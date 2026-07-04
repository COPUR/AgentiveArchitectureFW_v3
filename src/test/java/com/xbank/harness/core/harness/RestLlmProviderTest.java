package com.xbank.harness.core.harness;

import org.junit.jupiter.api.Test;

import java.util.List;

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
}
