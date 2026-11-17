# Data Architecture — AgentiveArchitectureFW_v3

The BDAT Data Architecture governs database-per-service isolation, vector compliance rules, Temporal event state, memory trust filtering, and zero-trust PII masking. Actual source paths under `src/main/java/com/xbank/harness/` are separated cleanly from planned/target items per [`docs/togaf_adm_cycle_review_v3.md`](docs/togaf_adm_cycle_review_v3.md).

## 1. Database-Per-Service Isolation (PostgreSQL RDS / HA StatefulSet)
*   **Physical Manifests** *(Implemented Baseline)*: [`infrastructure/k8s/05-postgres-ha.yaml`](infrastructure/k8s/05-postgres-ha.yaml) and [`compose.yaml`](compose.yaml) provision PostgreSQL with `pgvector` support and Secret-bound credentials (`postgres-credentials`).
*   **Current JPA Entity Mapping** *(Implemented Prototype)*: [`src/main/java/com/xbank/harness/compliance/adapter/out/persistence/RegulatoryRuleEntity.java`](src/main/java/com/xbank/harness/compliance/adapter/out/persistence/RegulatoryRuleEntity.java) models `vector(1536)` columns alongside [`RegulatoryRuleRepository.java`](src/main/java/com/xbank/harness/compliance/adapter/out/persistence/RegulatoryRuleRepository.java).
*   **Flyway Migrations & Domain Schemas** *(Planned — `EAF-US-013`)*: `src/main/resources/db/migration/` (`tbl_regulatory_rules`, isolated `tbl_accounts`, isolated CDE `tbl_cards` without cross-DB foreign keys, and TRA audit tables) is scheduled in [`BACKLOG.md`](BACKLOG.md) to replace `ddl-auto: update` outside `local`/`test`.

## 2. Distributed State & Intent-Driven Temporal Workflows (ADR-002)
*   **Implementation Code** *(Implemented)*: [`src/main/java/com/xbank/harness/orchestration/adapter/in/temporal/OpenFinanceWorkflowImpl.java`](src/main/java/com/xbank/harness/orchestration/adapter/in/temporal/OpenFinanceWorkflowImpl.java), [`TemporalConfig.java`](src/main/java/com/xbank/harness/orchestration/config/TemporalConfig.java), [`KafkaConfig.java`](src/main/java/com/xbank/harness/orchestration/config/KafkaConfig.java), and [`IntentListener.java`](src/main/java/com/xbank/harness/orchestration/adapter/in/kafka/IntentListener.java). *(Note: the legacy `TemporalOrchestrator` class under `com/xbank/harness/services/` is quarantined/deprecated.)*
*   **Mechanism**: Temporal orchestrates durable `OpenFinanceWorkflow` execution over `AgentiveTaskQueue` with isolated per-task session IDs and Kafka event ingestion, avoiding 2PC distributed locking.

## 3. Vector Compliance Rules (`pgvector`)
*   **Implementation Code** *(Implemented Adapter Boundary / Mock Embeddings)*: [`src/main/java/com/xbank/harness/compliance/adapter/out/persistence/VectorRuleAdapter.java`](src/main/java/com/xbank/harness/compliance/adapter/out/persistence/VectorRuleAdapter.java) and [`src/main/java/com/xbank/harness/agents/tools/VectorSearchService.java`](src/main/java/com/xbank/harness/agents/tools/VectorSearchService.java).
*   **Mechanism & Gap**: `VectorRuleAdapter` defines the persistence adapter boundary; replacing its mock embedding string with a production embedding provider and native `pgvector` similarity queries + regulatory fixture seeds is tracked in `EAF-US-012` / `EAF-US-013`.

## 4. Caching & Persistent Memory Trust Boundary
*   **Implementation Code** *(Implemented Guardrails)*: [`src/main/java/com/xbank/harness/core/memory/PersistentMemoryManager.java`](src/main/java/com/xbank/harness/core/memory/PersistentMemoryManager.java), [`MemoryTrustScorer.java`](src/main/java/com/xbank/harness/core/memory/MemoryTrustScorer.java), and [`src/main/java/com/xbank/harness/config/CacheConfig.java`](src/main/java/com/xbank/harness/config/CacheConfig.java) backed by HA Redis ([`infrastructure/k8s/04-redis-ha.yaml`](infrastructure/k8s/04-redis-ha.yaml)).
*   **Mechanism**: Before saving cross-session agent memory, `PersistentMemoryManager` sanitizes session IDs (SHA-256 suffix + path normalization against traversal), evaluates prompt-injection/secret/private-key patterns via `MemoryTrustScorer` (`[MEMORY_WRITE_BLOCKED]` on low trust), and masks PII/CHD. Encryption at rest for persisted session memory and a Redis/pgvector Semantic Cache Gate are tracked in `EAF-US-010` and `EAF-US-022`.

## 5. Zero-Trust Data Masking & Sanitization (ADR-004)
*   **Implementation Code** *(Implemented)*: [`src/main/java/com/xbank/harness/security/PiiMaskerFilter.java`](src/main/java/com/xbank/harness/security/PiiMaskerFilter.java) and [`src/main/java/com/xbank/harness/security/LogSanitizer.java`](src/main/java/com/xbank/harness/security/LogSanitizer.java).
*   **Mechanism**: Masks emails, UAE mobile numbers, UAE IBANs, and PAN-like card numbers before memory writes and sanitized logging. Extending masking coverage to customer IDs and log appender interception is tracked in `EAF-US-011`.
