# Technology Architecture - X_Bank V3 Directory Mapping

The BDAT Technology Architecture establishes the physical infrastructure boundaries, the MSK Kafka event backbone, containerization parameters, and localized GPU AI pipelines. It maps directly to our directory structure:

## 1. Containerization, Kong Gateway & EKS Deployment
*   **Implementation Code**: `app/Dockerfile` & `docker-compose.yml`
*   **Mechanism**:
    *   **Kong API Gateway**: Acts as the primary entry point and ingress security layer.
    *   `app/Dockerfile` containerizes our core Cognitive Orchestration Harness API, allowing it to run as a microservice pod on AWS EKS.
    *   `docker-compose.yml` provides a local development manifest, spin-up configuration, and environment networking to orchestrate all 5 agent containers and our local pgvector PostgreSQL database during technical sandbox PoT evaluations.

## 2. Apache Kafka (AWS MSK) Messaging Backbone
*   **Implementation Code**: `app/SecurityConfig.java` & `app/services/`
*   **Mechanism**:
    *   `app/SecurityConfig.java` defines the bootstrap servers and credential mappings for our AWS MSK Kafka cluster.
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
        *   `arch-governance-audit`: Used for writing error traces when the cognitive orchestrator halts the GitOps pipeline.

## 3. Localized Stateless Compute Cascades (Mixture of Experts)
*   **Implementation Code**: `vLLM container ports`
*   **Mechanism**: 
    *   **Model**: Llama-3-70B-Instruct running via Hugging Face pipelines (ADR-001).
    *   **Deployment**: Running on private GPU nodes on AWS EKS. Inbound prompts and payloads are routed to the localized model via vLLM container ports.
    *   **Sovereignty Boundary**: Meets strict CBUAE data residency guidelines. The local compute engine runs in isolation within our sovereign VPC boundary, completely blocked from the outbound public internet.
    *   **Semantic Vector Caching**: Deployed alongside the vLLM engine, a Redis/Qdrant memory store serves as a high-speed semantic cache to mitigate TTFT bottlenecks.

## 4. API Security, mTLS & DPoP Token Binding
*   **Mechanism**:
    *   All communication channels use Mutual TLS (mTLS) client certificates running over TLS 1.3.
    *   `app/security/CdeVerifier.java` acts as an active gate, enforcing that all ingress requests to the CDE contain cryptographically bound access tokens with valid DPoP signatures, preventing token hijacking.

## 5. Agent7, Agent9, and Agent10 Platform Readiness
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/Agent7DevSecOpsEngineer.java`, `src/main/java/com/xbank/harness/agents/tools/Agent9SreReviewer.java`, and `src/main/java/com/xbank/harness/agents/tools/Agent10BusinessArchitect.java`
*   **Mechanism**:
    *   Agent10 maps business flows to Envoy-style gateway controls for versioned routes, external authorization, rate limiting, canary, rollback, and route-level observability.
    *   Agent7 maps HLD/LLD stack information and CMDB deployment destination to brand-agnostic security evidence gates.
    *   Agent9 reviews Agent7 evidence, Agent6 load estimates, Agent8 projection controls, Nebras operational data, and DORA metrics before production release.
    *   Runtime readiness requires SLOs, JVM sizing, circuit breakers, outbox replay, Silver Copy rebuild, rollback drills, error-budget alerts, and HLD T-shirt sizing evidence.
