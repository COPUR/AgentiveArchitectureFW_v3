# Technology Architecture — AgentiveArchitectureFW_v3

The BDAT Technology Architecture defines the Java 26 / Spring Boot runtime, local container composition, Kubernetes/OpenShift manifests, Temporal + Kafka orchestration, and zero-trust security boundaries.

## 1. Runtime Build, Local Composition & Kubernetes Deployment
*   **Java & Build Toolchain** *(Implemented)*: [`pom.xml`](pom.xml) executes on the **Java 26 JVM runtime** with a **Java 21 LTS bytecode target** (`spring-boot-starter-parent` `3.2.3`, ByteBuddy `1.17.5`, JaCoCo `0.8.15`, Maven Enforcer `[21,)`). Spring Framework `6.1.4` ASM caps classfile scanning at Java 22, so upgrading Spring Boot to `4.1.x` for native `--release 26` classfiles is tracked in [`BACKLOG.md`](BACKLOG.md) (`EAF-US-025`).
*   **Local Sandbox & Container Image** *(Implemented)*: [`compose.yaml`](compose.yaml) launches PostgreSQL (`pgvector`), Redis, and Kafka-compatible Redpanda for local development with `-Dspring-boot.run.profiles=local`, while [`Dockerfile`](Dockerfile) builds the non-root multi-stage Java 26 JVM / Java 21 bytecode runtime image (`EAF-US-020`).
*   **OpenShift / Kubernetes Manifests** *(Implemented Baseline — [`infrastructure/k8s/`](infrastructure/k8s/00-namespace.yaml))*: Defines Namespace `xbank-agentive` (`00-namespace.yaml`), Harness Deployment with `podAntiAffinity`, liveness/readiness probes, and `postgres-credentials` Secret references (`01-deployment.yaml`), ClusterIP Service (`02-service.yaml`), TLS Route (`03-route.yaml`), Redis StatefulSet + headless Service (`04-redis-ha.yaml` pinned to `redis:7.2.5-alpine`, `04a-redis-headless.yaml`), PostgreSQL `pgvector` StatefulSet + headless Service (`05-postgres-ha.yaml` pinned to `pgvector/pgvector:pg16`, `05a-postgres-headless.yaml`), and `06-network-policy.yaml` (`EAF-US-019`).

![Managed Harness Deployment Topology](x_bank-core/deployment_managed_harness_v3.svg)

*(Diagram source: [`x_bank-core/deployment_managed_harness_v3.puml`](x_bank-core/deployment_managed_harness_v3.puml))*

## 2. Apache Kafka & Temporal Messaging Backbone
*   **Implementation Code** *(Implemented Configuration & Listener)*:
    *   [`src/main/java/com/xbank/harness/orchestration/config/KafkaConfig.java`](src/main/java/com/xbank/harness/orchestration/config/KafkaConfig.java) externalizes Kafka bootstrap configuration via Spring properties.
    *   [`src/main/java/com/xbank/harness/orchestration/config/TemporalConfig.java`](src/main/java/com/xbank/harness/orchestration/config/TemporalConfig.java) registers `OpenFinanceWorkflowImpl`, `RequirementOrchestratorActivitiesImpl`, and `AgentHarnessActivitiesImpl` on `AgentiveTaskQueue`.
    *   [`src/main/java/com/xbank/harness/orchestration/adapter/in/kafka/IntentListener.java`](src/main/java/com/xbank/harness/orchestration/adapter/in/kafka/IntentListener.java) consumes inbound intents and starts `OpenFinanceWorkflow`.
*   **Target-State Event Topics** *(Target Architecture)*: `arch-ingestion-topic`, `lld-generation-topic`, `compliance-alerts`, `temporal-intent-events`, and `arch-governance-audit`.

## 3. Localized Stateless Compute Cascades (Data Sovereignty Target)
*   **Implementation Code**: [`src/main/java/com/xbank/harness/core/harness/RestLlmProvider.java`](src/main/java/com/xbank/harness/core/harness/RestLlmProvider.java) + [`RequiredRuntimeConfigValidator.java`](src/main/java/com/xbank/harness/config/RequiredRuntimeConfigValidator.java).
*   **Mechanism**: Enforces fail-closed LLM endpoint/API-key configuration outside `local`/`test` profiles so the Managed Harness can target private VPC vLLM / SLM endpoints (`ADR-001`) without fallback URL leakage.

## 4. API Security, mTLS & DPoP Token Binding
*   **Implemented Guardrails**: `PiiMaskerFilter`, `LogSanitizer`, `MemoryEncryptionCodec` (AES-256-GCM at rest), `MemoryTrustScorer`, [`SecurityConfig.java`](src/main/java/com/xbank/harness/config/SecurityConfig.java), [`CdeVerifier.java`](src/main/java/com/xbank/harness/security/CdeVerifier.java) (executable FAPI2 DPoP `typ=dpop+jwt`/`htm`/`htu`/`jti` replay/`iat` freshness, mTLS `X-Client-Cert-SHA256` thumbprints, and CDE ingress checks), and Kubernetes Secret references (`postgres-credentials`) in `01-deployment.yaml` and `05-postgres-ha.yaml` (`EAF-US-018`).
