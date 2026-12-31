package com.xbank.harness.governance.domain;

/**
 * Classification of a {@code [DOCKER-REQ]} action request under the local-env governance protocol.
 */
public enum DockerRequestVerdict {
    DIRECT_ALLOWED,
    OWNER_APPROVAL_REQUIRED,
    FORBIDDEN
}
