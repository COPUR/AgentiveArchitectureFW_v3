package com.xbank.harness.integration.adapter.out.rest;

import com.xbank.harness.integration.application.port.out.CmdbPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Non-local REST adapter for {@link CmdbPort} (Alfabet CMDB REST API).
 */
@Component
@Profile("!local & !test")
public class RestCmdbAdapter implements CmdbPort {

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiToken;

    @Autowired
    public RestCmdbAdapter(
            @Value("${integration.alfabet.base-url:}") String baseUrl,
            @Value("${integration.alfabet.api-token:}") String apiToken) {
        this(new RestTemplate(), baseUrl, apiToken);
    }

    public RestCmdbAdapter(RestTemplate restTemplate, String baseUrl, String apiToken) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
        this.apiToken = apiToken;
    }

    @Override
    public String queryTopology(String domain) {
        String root = RestOutboundSupport.requireBaseUrl(baseUrl, "Alfabet CMDB");
        String cleanDomain = RestOutboundSupport.requireNonBlank(domain, "domain");
        String url = root + "/api/v1/topology?domain=" + RestOutboundSupport.encodeQuery(cleanDomain);
        return RestOutboundSupport.get(restTemplate, url, apiToken);
    }
}
