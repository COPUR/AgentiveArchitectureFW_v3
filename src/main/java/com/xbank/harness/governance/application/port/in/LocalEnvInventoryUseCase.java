package com.xbank.harness.governance.application.port.in;

import com.xbank.harness.governance.domain.DockerRequestDecision;
import com.xbank.harness.governance.domain.LocalEnvInventoryPublication;
import com.xbank.harness.governance.domain.LocalEnvInventorySnapshot;

import java.util.Optional;

/**
 * Hexagonal inbound port for governed {@code [LOCAL-ENV]} inventory publication and
 * {@code [DOCKER-REQ]} command guardrail evaluation ({@code XBF-21}).
 */
public interface LocalEnvInventoryUseCase {

    LocalEnvInventoryPublication publishSnapshot(LocalEnvInventorySnapshot snapshot);

    Optional<String> latestRenderedMarkdown(String repositoryScope);

    int publicationCount();

    DockerRequestDecision evaluateDockerRequest(String requestHeader, String requestBody);
}
