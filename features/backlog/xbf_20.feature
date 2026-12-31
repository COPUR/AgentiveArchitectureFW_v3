@XBF-20 @UC-XBF-BACKLOG @XBF-FS-BACKLOG @XBF-F-20 @EAF-US-017 @kaneo-backlog
Feature: Externalize AgentConfiguration out of hardcoded OpenFinanceWorkflowImpl fields
  As the platform architecture owner
  I want AgentConfiguration (system prompts, allowed tools, and permissions) loaded from YAML and Kubernetes ConfigMap properties keyed by agent ID and task type
  So that OpenFinanceWorkflowImpl contains zero hardcoded prompt, tool, or permission fields and agent behaviour can be updated without recompiling workflow code

  @happy @externalized-config @temporal
  Scenario: OpenFinanceWorkflowImpl resolves AgentConfiguration from externalized YAML properties keyed by agent ID and task type
    Given externalized YAML and ConfigMap agent profiles keyed by agent ID and task type
    When OpenFinanceWorkflowImpl executes tasks specifying agent ID and task type in TestWorkflowEnvironment
    Then each task receives the matching system prompt, enabled tools, and permissions resolved through the activity boundary
    And OpenFinanceWorkflowImpl contains zero hardcoded system prompts, tool names, or permission strings

  @negative @fail-closed
  Scenario: Unknown agent ID, unknown task type, or incomplete YAML profile fails closed
    Given an unknown agent ID, an unknown task type, or a YAML profile missing a required system prompt
    When ConfigurationManager resolves the AgentConfiguration
    Then resolution fails closed with an explicit IllegalArgumentException and writes no partial state

  @idempotency @defensive-copy
  Scenario: Repeated configuration lookups for the same agent ID and task type are idempotent and isolated
    Given a valid externalized YAML profile for an agent ID and task type
    When ConfigurationManager resolves the configuration twice and the caller mutates the returned lists
    Then subsequent lookups return identical unmodified copies without side effects

  @k8s @configmap
  Scenario: Kubernetes ConfigMap manifest and Deployment wire externalized agent properties
    Given infrastructure/k8s/01a-agent-configmap.yaml and infrastructure/k8s/01-deployment.yaml
    When the deployment configuration is inspected
    Then the ConfigMap defines agents.profiles keyed by agent ID and task type and is mounted into the harness container
