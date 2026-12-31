package com.xbank.harness.integration.adapter.out.rest;

import com.xbank.harness.integration.application.port.out.TraceabilityPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Non-local REST adapter for {@link TraceabilityPort} (Jama Connect REST API).
 */
@Component
@Profile("!local & !test")
public class RestTraceabilityAdapter implements TraceabilityPort {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiToken;

    @Autowired
    public RestTraceabilityAdapter(
            @Value("${integration.jama.base-url:}") String baseUrl,
            @Value("${integration.jama.api-token:}") String apiToken) {
        this(new RestTemplate(), baseUrl, apiToken);
    }

    public RestTraceabilityAdapter(RestTemplate restTemplate, String baseUrl, String apiToken) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.apiToken = apiToken;
    }

    @Override
    public String linkRequirementTrace(String requirementId, String artifactRef) {
        String root = RestOutboundSupport.requireBaseUrl(baseUrl, "Jama");
        String cleanReq = RestOutboundSupport.requireNonBlank(requirementId, "requirementId");
        String cleanRef = RestOutboundSupport.requireNonBlank(artifactRef, "artifactRef");
        return RestOutboundSupport.postJson(
                restTemplate,
                root + "/rest/v1/relationships",
                apiToken,
                Map.of("fromItem", cleanReq, "toItem", cleanRef));
    }
}
