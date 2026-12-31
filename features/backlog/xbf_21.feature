@XBF-21 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-21 @kaneo-backlog
Feature: Governed local environment inventory and Docker request guardrail policy
  As the platform governance owner of Agentive Enterprise Architecture
  I want local environment inventory snapshots (Docker containers, protected agent-squads MCP services, Docker MCP Toolkit profiles, read-only resource caps, and installed tools) and `[DOCKER-REQ]` action requests validated and rendered deterministically with zero secret exposure
  So that local-env-sync inventory updates remain secret-free, idempotent, and protected infrastructure cannot be mutated by unapproved commands

  @happy @inventory @secret-free
  Scenario: Valid local environment inventory renders all 6 deterministic sections without exposing secrets
    Given a local environment snapshot with Kaneo API health 200, protected agent-squads containers, auxiliary containers, Docker MCP Toolkit profiles, read-only resource limits, and installed tool versions
    When LocalEnvInventoryService publishes and renders the LOCAL-ENV Markdown inventory
    Then all 6 inventory sections (Kaneo/MCP protected services, other containers, Docker MCP Toolkit, read-only Docker resources, installed tools, and Kai DOCKER-REQ protocol) are rendered deterministically
    And zero secret, token, password, or personal identity values appear in the rendered output

  @negative @fail-closed @secret-leak
  Scenario: Inventory inputs containing secret/token values, command or header lines, or non-200 Kaneo health fail closed
    Given a local environment snapshot containing an embedded token, Authorization header, client command line, or unhealthy Kaneo API status
    When LocalEnvInventoryService attempts to publish the snapshot
    Then publication fails closed with an explicit error code and writes no partial state to the persisted inventory store

  @negative @docker-req @guardrails
  Scenario: DOCKER-REQ command parser enforces direct, approval-gated destructive, and forbidden Docker operation rules
    Given the Kai `[DOCKER-REQ]` command guardrail policy with a maximum of 5 sequential `CMD:` lines
    When a request contains safe operations (`ps`, `logs`, `run req-smoke ...`, `compose stack up`, `mcp ls`)
    Then the policy classifies the request as `DIRECT_ALLOWED`
    When a request contains destructive operations (`rm`, `rmi`, `compose stack down`, `mcp remove`)
    Then the policy classifies the request as `OWNER_APPROVAL_REQUIRED` for a Proposed DEC board card
    When a request targets `agent-squads-*`, runs `system prune` or `volume rm`, mounts `docker.sock` or `--privileged`, reads secrets/env, alters resource caps, runs a container without the `req-` prefix, or exceeds 5 `CMD:` lines
    Then the policy rejects the request fail-closed with an explicit violation code and zero state change

  @idempotency @deterministic
  Scenario: Re-publishing an equivalent local environment snapshot is idempotent and creates no duplicate records
    Given a valid local environment snapshot has already been published for repository scope "all"
    When an equivalent snapshot with unordered container, profile, and tool entries is published again
    Then the rendered Markdown and SHA-256 digest are byte-identical, the verdict is idempotent, and no duplicate snapshot file or history entry is written
