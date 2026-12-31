package com.xbank.harness.integration.adapter.out.rest;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class RestOutboundSupport {

    private RestOutboundSupport() {
    }

    static String requireBaseUrl(String baseUrl, String integrationName) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException(
                    "Missing Twelve-Factor base URL for non-local " + integrationName + " REST adapter");
        }
        String trimmed = baseUrl.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    static String encodeQuery(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    static String get(RestTemplate restTemplate, String url, String apiToken) {
        HttpHeaders headers = buildHeaders(apiToken, false);
        ResponseEntity<String> resp = restTemplate.exchange(
                URI.create(url), HttpMethod.GET, new HttpEntity<>(headers), String.class);
        return resp.getBody() == null ? "" : resp.getBody();
    }

    static String postJson(RestTemplate restTemplate, String url, String apiToken, Map<String, Object> body) {
        HttpHeaders headers = buildHeaders(apiToken, true);
        ResponseEntity<String> resp = restTemplate.exchange(
                URI.create(url), HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
        return resp.getBody() == null ? "" : resp.getBody();
    }

    private static HttpHeaders buildHeaders(String apiToken, boolean jsonBody) {
        HttpHeaders headers = new HttpHeaders();
        if (jsonBody) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }
        if (apiToken != null && !apiToken.isBlank()) {
            headers.setBearerAuth(apiToken.trim());
        }
        return headers;
    }
}
