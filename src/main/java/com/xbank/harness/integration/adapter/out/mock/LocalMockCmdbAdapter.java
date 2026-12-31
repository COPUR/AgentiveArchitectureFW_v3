package com.xbank.harness.integration.adapter.out.mock;

import com.xbank.harness.integration.application.port.out.CmdbPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Deterministic local/test mock adapter for {@link CmdbPort}.
 */
@Component
@Profile({"local", "test"})
public class LocalMockCmdbAdapter implements CmdbPort {

    @Override
    public String queryTopology(String domain) {
        if (domain == null || domain.isBlank()) {
            throw new IllegalArgumentException("CMDB domain must not be blank");
        }
        return "TOPOLOGY_DATA_FOR_" + domain.trim() + ": { \"schema\": \"PUBLIC_S3_BUCKET\" }";
    }
}
