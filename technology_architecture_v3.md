# Technology Architecture — AgentiveArchitectureFW_v3

The BDAT Technology Architecture defines the Java 26 / Spring Boot runtime, local container composition, Kubernetes/OpenShift manifests, Temporal + Kafka orchestration, and zero-trust security boundaries.

## 1. Runtime Build, Local Composition & Kubernetes Deployment
*   **Java & Build Toolchain** *(Implemented)*: [`pom.xml`](pom.xml) executes on the **Java 26 JVM runtime** with a **Java 21 LTS bytecode target** (`spring-boot-starter-parent` `3.2.3`, ByteBuddy `1.17.5`, JaCoCo `0.8.15`, Maven Enforcer `[21,)`). Spring Framework `6.1.4` ASM caps classfile scanning at Java 22, so upgrading Spring Boot to `4.1.x` for native `--release 26` classfiles is tracked in [`BACKLOG.md`](BACKLOG.md) (`EAF-US-025`).
*   **Local Sandbox** *(Implemented)*: [`compose.yaml`](compose.yaml) launches PostgreSQL (`pgvector`), Redis, and Kafka-compatible Redpanda for local development with `-Dspring-boot.run.profiles=local`. *(No root `app/Dockerfile` or `docker-compose.yml` exists; container packaging is tracked in `EAF-US-020`.)*
*   **OpenShift / Kubernetes Manifests** *(Initial Baseline — Hardening Tracked in `EAF-US-019`)*: [`infrastructure/k8s/`](infrastructure/k8s/00-namespace.yaml) defines Namespace `xbank-agentive` (`00-namespace.yaml`), Harness Deployment with `podAntiAffinity` and `postgres-credentials` Secret references (`01-deployment.yaml`), ClusterIP Service (`02-service.yaml`), TLS Route (`03-route.yaml`), Redis StatefulSet (`04-redis-ha.yaml`), and PostgreSQL `pgvector` StatefulSet (`05-postgres-ha.yaml`). Missing headless Services (`redis-headless`, `postgres-headless`), pinned image digests, health probes, and NetworkPolicies are open under `EAF-US-019`.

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
*   **Implemented Guardrails**: `PiiMaskerFilter`, `LogSanitizer`, `MemoryTrustScorer`, and Kubernetes Secret references (`postgres-credentials`) in `01-deployment.yaml` and `05-postgres-ha.yaml`.
*   **Planned / Shell Components (`EAF-US-018`)**: [`src/main/java/com/xbank/harness/config/SecurityConfig.java`](src/main/java/com/xbank/harness/config/SecurityConfig.java) and [`src/main/java/com/xbank/harness/security/CdeVerifier.java`](src/main/java/com/xbank/harness/security/CdeVerifier.java) exist as shells and are scheduled in [`TODO.md`](TODO.md) for executable OAuth 2.1, DPoP proof, and mTLS `X-Client-Cert-SHA256` validation.
