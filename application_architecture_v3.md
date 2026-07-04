# Application Architecture - X_Bank V3 Directory Mapping

The BDAT Application Architecture manages our low-level API endpoints, the multi-agent containers, and our automated Semantic Triangle code checks. It maps directly to our directory structure and follows the core design principle: **Agent = Model + Harness + Bounded Specialization**.

## 1. Low-Level API Specifications
*   **Implementation Code**: `app/Application.java` & `app/Entities.java`
*   **Mechanism**:
    *   `app/Application.java` defines our core REST and FAPI2-compliant API routes:
        *   `GET /api/v1/accounts/{accountId}/balance` (for account balance queries over mTLS).
        *   `POST /api/v1/cards/authorize` (for secure, token-based card authorizations inside the isolated CDE).
    *   `app/Entities.java` defines the Jackson JSON schemas representing input and output payloads (e.g., DPoP signature models, Cert-hash validations, and JSON schemas).

## 2. Kong Agent Gateway & Security (State 0)
*   **Mechanism**: Acts as the ingress controller. Webhooks hit the Kong Agent Gateway where the Security LLM layer scans for prompt injection. The Semantic Cache is checked here to bypass full execution if this is a duplicated intent.

## 3. The Dynamic Tool Domains (Managed Harness Architecture)
Our specialized agent personas are mapped directly to X_Bank's organizational topology (Bounded Specialization) and act as Toolsets for the dynamic `AgentHarness`:

*   **Agent 1 (Ingestion & Context Collector - Squad Tier)**: Implemented in `src/main/java/com/xbank/harness/ingestion/`. Tools to poll Jira backlog streams and extract HLD/LLD specs from Confluence XHTML.
*   **Agent 2 (Infrastructure & Topology - Squad Tier)**: Implemented in `src/main/java/com/xbank/harness/topology/`. Translates logical contexts into LLD schema definitions, mapping active database topologies using `VectorSearchService` and CMDB GraphQL APIs.
*   **Agent 3 (Regulatory Compliance Gate - Guild Tier)**: Implemented in `src/main/java/com/xbank/harness/compliance/`. Intercepts schemas, executes graceful degradation over vector embeddings (pgvector/Qdrant) for CBUAE/PCI-DSS v4 rules, and employs memory write-filters.
*   **Agent 4 (HITL Governance Facilitator - Tribe Tier)**: Implemented in `src/main/java/com/xbank/harness/governance/`. Coordinates stakeholders via Enterprise IdP (RBAC) and compiles CAB/ARB board slides (`JiraConnector`).
*   **Agent 5 (Cognitive Quality Auditor - Chapter Tier)**: Implemented in `src/main/java/com/xbank/harness/quality/`. Performs Semantic Triangle checks on running code and computes anonymized DORA telemetry.
*   **Agent 10 (Business Architect - Business Architecture Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent10BusinessArchitect.java`. Establishes OPF business capability, value stream, Nebras Standards/Ozone Connect/API Hub alignment, Envoy-style gateway policy posture, and FINOS-aligned architecture inputs before technical decomposition.
*   **Agent 6 (OPF Microservices Layer HLD/LLD Software Architect - Center of Excellence Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent6OpfMicroservicesArchitect.java`. Closes the Agent-FTE to ACL/Mediator gap by generating OPF domain HLD/LLD boilerplate, hexagonal package boundaries, ACL mappings, mediator commands, transactional outbox flows, Silver Copies, load estimates, and JVM/resilience guidance.
*   **Agent 7 (FullStack Brand-Agnostic DevSecOps Engineer - Platform Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent7DevSecOpsEngineer.java`. Builds technology-stack-aware DevSecOps evidence gates from CMDB deployment destinations without locking the architecture to one tool vendor.
*   **Agent 8 (DATA Architect - Data Governance Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent8DataArchitect.java`. Analyzes Agent6 LLD output and Agent10 capability context against Jira/Confluence data bibles, then produces regulated LFI data requirements, contracts, retention, lineage, lifecycle, Silver Copy, ABAC/provenance, and projection/indexing controls.
*   **Agent 9 (SRE Reviewer - Reliability Tier)**: Implemented as `src/main/java/com/xbank/harness/agents/tools/Agent9SreReviewer.java`. Reviews Agent6 LLDs and Agent7 evidence with Nebras operational data and DORA metrics, then emits SLOs, JVM tuning, SRE-agent workflows, HLD T-shirt sizing, error budget checks, runbooks, and Jira add-ons for the next SDLC release.

The reusable design pattern skillset for these tools is implemented in `src/main/java/com/xbank/harness/architecture/skillset/OpfArchitectureSkillset.java` and documented in `x_bank-core/9_opf_microservices_automation_line_v3.md`.

## 4. The Semantic Triangle Code Reconciliation Check
*   **Implementation Code**: `app/evaluation/TriangleValidator.java` & `app/evaluation/QualityGates.java`
*   **Mechanism**:
    *   The `TriangleValidator.java` programmatically compares the running source code (GitHub) with the approved logical architecture models (HLD/LLD) and Confluence requirements (PRD).
    *   The `QualityGates.java` component acts as a blocking check inside our CI/CD workflow, preventing ArgoCD from sync-deploying code to Kubernetes EKS if any specification drift is detected.
