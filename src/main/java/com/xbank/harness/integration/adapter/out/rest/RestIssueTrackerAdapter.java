package com.xbank.harness.integration.adapter.out.rest;

import com.xbank.harness.integration.application.port.out.IssueTrackerPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Non-local REST adapter for {@link IssueTrackerPort} (Jira REST API v3).
 */
@Component
@Profile("!local & !test")
public class RestIssueTrackerAdapter implements IssueTrackerPort {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiToken;

    @Autowired
    public RestIssueTrackerAdapter(
            @Value("${integration.jira.base-url:}") String baseUrl,
            @Value("${integration.jira.api-token:}") String apiToken) {
        this(new RestTemplate(), baseUrl, apiToken);
    }

    public RestIssueTrackerAdapter(RestTemplate restTemplate, String baseUrl, String apiToken) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.apiToken = apiToken;
    }

    @Override
    public String createTicket(String title, String description) {
        String root = RestOutboundSupport.requireBaseUrl(baseUrl, "Jira");
        String cleanTitle = RestOutboundSupport.requireNonBlank(title, "title");
        String cleanDesc = RestOutboundSupport.requireNonBlank(description, "description");
        return RestOutboundSupport.postJson(
                restTemplate,
                root + "/rest/api/3/issue",
                apiToken,
                Map.of("fields", Map.of("summary", cleanTitle, "description", cleanDesc)));
    }
}
