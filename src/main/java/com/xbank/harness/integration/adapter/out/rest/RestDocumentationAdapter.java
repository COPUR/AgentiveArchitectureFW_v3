package com.xbank.harness.integration.adapter.out.rest;

import com.xbank.harness.integration.application.port.out.DocumentationPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Non-local REST adapter for {@link DocumentationPort} (Confluence REST API).
 */
@Component
@Profile("!local & !test")
public class RestDocumentationAdapter implements DocumentationPort {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiToken;

    @Autowired
    public RestDocumentationAdapter(
            @Value("${integration.confluence.base-url:}") String baseUrl,
            @Value("${integration.confluence.api-token:}") String apiToken) {
        this(new RestTemplate(), baseUrl, apiToken);
    }

    public RestDocumentationAdapter(RestTemplate restTemplate, String baseUrl, String apiToken) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.apiToken = apiToken;
    }

    @Override
    public String searchDocumentation(String pageTitle) {
        String root = RestOutboundSupport.requireBaseUrl(baseUrl, "Confluence");
        String cleanTitle = RestOutboundSupport.requireNonBlank(pageTitle, "pageTitle");
        String url = root + "/wiki/rest/api/content?title=" + RestOutboundSupport.encodeQuery(cleanTitle);
        return RestOutboundSupport.get(restTemplate, url, apiToken);
    }
}
