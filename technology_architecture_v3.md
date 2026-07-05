# Technology Architecture - EA-Agentive-Platform v3

The technology architecture defines the runtime boundaries that make agent execution controllable: gateway policy, ECA pre-flight, Temporal/Kafka orchestration, model-agnostic routing, economy gates, observability, and deployment isolation.

## 1. Containerization, Kong Gateway & EKS Deployment
*   **Implementation Code**: `infrastructure/k8s/` for deployment manifests; Dockerfile and local compose sandbox remain planned.
*   **Implementation Status**: OpenShift/Kubernetes manifests exist. Kong gateway, Dockerfile, and local compose are target-state/backlog items.
*   **Mechanism**:
    *   **Kong API Gateway**: Acts as the primary entry point and ingress security layer.
    *   A future Dockerfile should containerize the core Managed Agent Harness API, allowing it to run as a microservice pod on Kubernetes/OpenShift.
    *   A future compose sandbox should provide local PostgreSQL/pgvector, Redis, Kafka, and Temporal dependencies during technical PoT evaluations.

## 2. Apache Kafka (AWS MSK) Messaging Backbone
*   **Implementation Code**: `src/main/java/com/xbank/harness/orchestration/config/KafkaConfig.java`, `src/main/java/com/xbank/harness/orchestration/adapter/in/kafka/IntentListener.java`, and `src/main/java/com/xbank/harness/services/`
*   **Implementation Status**: Kafka listener exists and core bootstrap, group id, max-poll records, listener concurrency, and intent topic are externalized through environment-backed Spring configuration. Production MSK authentication, topic ACLs, and topic governance remain planned.
*   **Mechanism**:
    *   `application.yml` and `KafkaConfig.java` define the bootstrap server boundary for the Kafka cluster using `SPRING_KAFKA_BOOTSTRAP_SERVERS`, `SPRING_KAFKA_CONSUMER_GROUP_ID`, `SPRING_KAFKA_CONSUMER_MAX_POLL_RECORDS`, and `SPRING_KAFKA_LISTENER_CONCURRENCY`.
    *   `IntentListener` listens to `${harness.kafka.intent-topic}` instead of a hardcoded topic, preserving local defaults while supporting environment-specific routing.
    *   Our core services publish and consume messages over distinct event-driven topics:
        *   `arch-ingestion-topic`: Maintained by Agent 1 to broadcast ingested context.
        *   `lld-generation-topic`: Maintained by Agent 2 to broadcast LLD designs.
        *   `compliance-alerts`: Maintained by Agent 3 to broadcast audit decisions.
        *   `business-architecture-events`: Maintained by Agent 10 to broadcast capability, Nebras, gateway, FINOS, and HLD handoff decisions.
        *   `opf-microservice-designs`: Maintained by Agent 6 to broadcast approved ACL, mediator, outbox, and Silver Copy design artifacts.
        *   `devsecops-evidence-events`: Maintained by Agent 7 to broadcast pipeline evidence and deployment readiness.
        *   `data-architecture-events`: Maintained by Agent 8 to broadcast data contract, retention, lineage, and lifecycle decisions.
        *   `sre-release-review-events`: Maintained by Agent 9 to broadcast SLO, error budget, JVM, runbook, and next-release backlog decisions.
        *   `temporal-intent-events`: Managed by Temporal orchestrator for distributed transaction state.
        *   `arch-governance-audit`: Used for writing error traces when the managed harness halts the GitOps pipeline.

## 3. Model-Agnostic Compute Cascades (Mixture of Experts)
*   **Implementation Code**: `src/main/java/com/xbank/harness/core/harness/LlmProvider.java`, `ModelCatalog.java`, `ModelSelector.java`, `LlmModelProfile.java`, `RestLlmProvider.java`, `src/main/java/com/xbank/harness/core/economy/`, and `src/main/resources/application.yml`
*   **Mechanism**:
    *   **Model catalog**: GPT, Claude, Gemini, local vLLM, and future providers are represented as `LlmModelProfile` entries with capabilities, model name, provider metadata, endpoint, cost, quality, benchmark, latency, and context-window scores.
    *   **Automated selection**: `ModelSelector` chooses the best eligible model profile per agent task. Agent config supplies required capabilities and routing weights; it should not hard-code one model unless a deterministic override is explicitly needed.
    *   **Provider abstraction**: `LlmProvider` is the harness boundary. `RestLlmProvider` currently sends OpenAI-compatible REST payloads, so external models can be reached through compatible gateways or local vLLM endpoints. Native Claude/Gemini/Bedrock adapters can be added behind the same interface.
    *   **Sovereignty boundary**: Local profiles can route to private GPU nodes or sovereign VPC endpoints when regulated data cannot leave the controlled boundary.
    *   **Semantic vector caching**: A Redis/Qdrant memory store is the target high-speed semantic cache to mitigate TTFT and repeated-inference cost.
    *   **AI economy controls**: `TokenEstimator`, `PromptContextCompiler`, and `AiEconomyLedger` estimate demand, compact context, enforce cost/token budgets, and journal model-call economics by Jira/work item before external provider spend occurs.
    *   **JVM resilience controls**: `RestLlmProvider` now applies configurable connect timeout, request timeout, and max concurrent request bulkhead settings through `LLM_PROVIDER_CONNECT_TIMEOUT_MS`, `LLM_PROVIDER_REQUEST_TIMEOUT_MS`, and `LLM_PROVIDER_MAX_CONCURRENT_REQUESTS`.
    *   **Java 26 HTTP client path**: The build baseline is Java 26 and the LLM outbound adapter uses the Java 26 `HttpClient` with HTTP/3 as the preferred protocol while preserving provider-agnostic request construction.

## 4. Twelve-Factor and JVM Runtime Fit
*   **Implementation Code**: `pom.xml`, `src/main/java/com/xbank/harness/config/ProductionReadinessValidator.java`, `src/main/java/com/xbank/harness/core/harness/RestLlmProvider.java`, `src/main/java/com/xbank/harness/orchestration/config/KafkaConfig.java`, and `src/main/java/com/xbank/harness/observability/`
*   **Mechanism**:
    *   **Java baseline**: Maven compiler and enforcer rules now require Java 26. Local verification ran on JDK 26.0.1. Spring Boot is aligned to the Java 26-compatible 4.1 generation.
    *   **Config**: Production-sensitive values are loaded from environment-backed Spring properties. `ProductionReadinessValidator` fails startup outside the `local` profile if database password, Redis password, Kafka bootstrap, or enabled model profile endpoint/API key/model values are missing.
    *   **Logs**: Runtime services use SLF4J structured logging instead of direct console writes, keeping logs event-stream friendly for Kubernetes/OpenShift collection.
    *   **Backing services**: Kafka, Redis, PostgreSQL, and model providers are treated as attached resources. Local defaults remain available only as developer convenience and are rejected by the production validation gate where unsafe.
    *   **Concurrency protection**: The LLM outbound path uses a semaphore bulkhead and timeout budgets so a slow or saturated provider cannot consume unbounded JVM request threads.
    *   **Traceability**: Kafka ingress accepts W3C `traceparent`/`tracestate`; Temporal workflow execution, agent configuration, LLM HTTP calls, and economy ledger entries preserve trace identity.
    *   **Epoch audit time**: Runtime audit records use epoch milliseconds and epoch seconds as canonical machine timestamps, with ISO UTC retained only where useful for human readability.
    *   **Remaining hardening**: graceful shutdown tuning, actuator health/readiness probes, Micrometer metrics, rate limits, and persistent economy metering remain production backlog items.

## 5. AI Economy, Metering, and ROI Controls
*   **Implementation Code**: `src/main/java/com/xbank/harness/core/economy/TokenEstimator.java`, `PromptContextCompiler.java`, `AiEconomyLedger.java`, and `src/main/java/com/xbank/harness/core/config/AgentConfiguration.java`
*   **Mechanism**:
    *   Budget controls are enforced in the harness loop, not in an optional optimizer service, so a failed optimizer cannot stop model execution governance.
    *   Estimated cost is calculated from configured model-profile rates and projected token demand. Exact provider billing reconciliation remains a planned adapter responsibility because each provider reports usage differently.
    *   The current ledger is in-memory and testable. The target platform should persist ledger events into a governed metering store and emit SLO/FinOps metrics to Dynatrace or CloudWatch.
    *   ROI should be measured by architecture-cycle compression, defect/risk avoidance, reduced rework, automated evidence reuse, and cost-per-accepted-architecture-decision rather than raw token spend alone.
    *   A future prompt optimizer can be added as a horizontally scalable advisory component that proposes smaller prompt packs, cache candidates, and model-route hints; it must be bypassable and must not own the synchronous hard gate.

## 6. API Security, mTLS & DPoP Token Binding
*   **Mechanism**:
    *   All communication channels use Mutual TLS (mTLS) client certificates running over TLS 1.3.
    *   `src/main/java/com/xbank/harness/security/CdeVerifier.java` provides an executable deterministic gate for CDE route checks: mTLS certificate hash format, token-bound certificate hash match, DPoP proof presence, and `cde:access` scope. Full cryptographic JWS validation remains a planned hardening step.

## 7. Agent7, Agent9, and Agent10 Platform Readiness
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/Agent7DevSecOpsEngineer.java`, `src/main/java/com/xbank/harness/agents/tools/Agent9SreReviewer.java`, and `src/main/java/com/xbank/harness/agents/tools/Agent10BusinessArchitect.java`
*   **Mechanism**:
    *   Agent10 maps business flows to Envoy-style gateway controls for versioned routes, external authorization, rate limiting, canary, rollback, and route-level observability.
    *   Agent7 maps HLD/LLD stack information and CMDB deployment destination to brand-agnostic security evidence gates.
    *   Agent9 reviews Agent7 evidence, Agent6 load estimates, Agent8 projection controls, Nebras operational data, and DORA metrics before production release.
    *   Runtime readiness requires SLOs, JVM sizing, circuit breakers, outbox replay, Silver Copy rebuild, rollback drills, error-budget alerts, and HLD T-shirt sizing evidence.
