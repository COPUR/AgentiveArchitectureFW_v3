# Data Architecture - EA-Agentive-Platform v3

The data architecture governs isolation, context provenance, vector-backed compliance checks, memory write controls, Temporal event state, and evidence retention. Its purpose is to let Agent-FTEs use data safely without weakening ownership, regulatory boundaries, or auditability.

## 1. Database-Per-Service Isolation (PostgreSQL RDS Multi-AZ)
*   **Implementation Code**: Planned Flyway migrations under `src/main/resources/db/migration/`.
*   **Implementation Status**: `pom.xml` includes Flyway, but the migration directory and schema baseline are still TODOs.
*   **Mechanism**: Database schemas should be maintained and migrated using versioned migration scripts. These scripts separate the co-located monolithic database into physically isolated schemas:
    *   `tbl_accounts`: Created and managed using isolated schemas (matching `src/main/java/com/xbank/harness/Entities.java` or future DTO/entity definitions).
    *   `tbl_cards` (Isolated CDE): Maintained on a physically separate RDS instance with zero database-level foreign key references to accounts.

## 2. Distributed State & Intent-Driven Temporal Workflows (ADR-002)
*   **Implementation Code**: `src/main/java/com/xbank/harness/orchestration/adapter/in/kafka/IntentListener.java`, `src/main/java/com/xbank/harness/orchestration/adapter/in/temporal/ManagedHarnessWorkflowImpl.java`
*   **Mechanism**: Since databases are isolated, cross-service transactions are coordinated asynchronously. Kafka intent events trigger the managed Temporal workflow, which delegates task execution to `AgentHarness` with isolated session state. Business-level compensating transactions remain target-state for domain microservices.

## 3. Vector Compliance Rules (pgvector)
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/VectorSearchService.java`; seed script and regulation baseline remain planned.
*   **Mechanism**:
    *   A future seed process should vectorize approved regulatory texts and seed them into PostgreSQL/pgvector with provenance and version metadata.
    *   During design evaluations, Agent 3 evaluates payloads via LLM cascades. If inference fails, it gracefully degrades to deterministic or vector-backed rules through `VectorSearchService.java` and the compliance domain.

## 4. Semantic Vector Cache (Redis/Qdrant)
*   **Implementation Code**: Planned semantic cache manager; Redis configuration exists in `src/main/java/com/xbank/harness/config/CacheConfig.java` and `src/main/resources/application.yml`.
*   **Mechanism**: The target cache operates ahead of the LLM inference layer at the gateway/control plane. It stores previously validated prompts and their embeddings. If a structurally similar architectural intent is detected, it returns the cached response, reducing Time-to-First-Token (TTFT) latency. Persistent Memory Banks employ strict write-filters to reduce stored prompt-injection and sensitive-data risk.

## 5. Zero-Trust Data Masking & Sanitization (ADR-004)
*   **Implementation Code**: `src/main/java/com/xbank/harness/security/PiiMaskerFilter.java` & `src/main/java/com/xbank/harness/security/LogSanitizer.java`
*   **Mechanism**:
    *   `PiiMaskerFilter.java` masks email, UAE phone, UAE IBAN, and PAN-like values before memory persistence and logging.
    *   `LogSanitizer.java` provides a reusable sanitization wrapper. Full logging interception and encryption-backed masking remain planned hardening work.

## 6. Agent8 Regulated LFI Data Architecture
*   **Implementation Code**: `src/main/java/com/xbank/harness/agents/tools/Agent8DataArchitect.java`
*   **Mechanism**:
    *   Agent8 consumes Agent6 LLD summaries, Agent10 business capability context, consent models, query needs, and Jira/Confluence data bibles.
    *   It produces service-owned write models, Silver Copy read models, API/event contracts, retention classes, lineage fields, lifecycle controls, and projection/indexing plans.
    *   It applies microservice data patterns learned from FTGO, PiggyMetrics, and related references: database-per-service, saga consistency, CQRS projections, transactional outbox, event-sourced audit, and API gateway aggregation boundaries.
    *   It enforces explicit Data Mapper and Repository boundaries so JPA entities, event payloads, DTOs, and domain objects do not collapse into one schema.
    *   It requires migration-backed schema evolution, consent-cached ABAC, field-level readRole/writeRole, provenance stamps, approved indexes for query/filter/sort fields, and no raw PII/CDE in logs, memory, vector stores, Jira text, or telemetry.
    *   It exposes reconciliation lag, projection readiness, schema version, trust score, and lineage metadata to Agent9 for SRE review and HLD sizing.
