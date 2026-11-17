Part 2: Strategic Decisions - X_Bank Agent-Native Architecture Framework
2.1 ADR-001: Localized AI Orchestration for Data Sovereignty
	•	Status: APPROVED
	•	Context: Under the Central Bank of the UAE (CBUAE) Cloud Computing Regulation, sensitive metadata, infrastructure IP locations, or system boundaries must not reside outside the sovereign borders of the UAE.
	•	Decision: Run all agent reasoning models locally inside X_Bank's private VPC on AWS EKS using Hugging Face pipelines and containerized vLLM endpoints. External model calls are strictly blocked.
	•	Consequences: Complete compliance with data sovereignty regulations. Requires dedicated GPU node pools on AWS EKS, increasing infrastructure costs.
2.2 ADR-002: Event-Driven Transaction Temporal Pattern
	•	Status: APPROVED
	•	Context: Decoupling the legacy cards and account ledger into distributed services breaks direct database foreign keys, introducing potential data inconsistency risks.
	•	Decision: Implement the Intent-Driven Multi-Agent Workflows (Temporal + Kafka) managed via Apache Kafka (AWS MSK). All state changes are broadcast as events, with dedicated compensating rollbacks to maintain eventual consistency.
	•	Consequences: Avoids heavyweight distributed locking (2PC), preserving database throughput. Requires strict idempotency checks on ledger tables.
2.3 ADR-003: OAuth 2.1 & FAPI2 Compliance for Open Banking
	•	Status: APPROVED
	•	Context: Under UAECB Open Finance Circular 3/2025, APIs must follow financial-grade security patterns.
	•	Decision: Enforce OAuth 2.1 authorization code flow with PKCE, coupled with mTLS and DPoP (Demonstrating Proof-of-Possession).
	•	Consequences: Complete protection against token leakage and unauthorized transit.
2.4 ADR-004: Zero-Trust Log Sanitization & Memory Scrubbing
	•	Status: APPROVED (Baseline Implemented)
	•	Context: GDPR Article 32, PCI-DSS v4, and UAE data protection mandates prohibit plaintext PII (emails, UAE IBANs, UAE mobile numbers) or cardholder data (PANs) from leaking into diagnostic logs, LLM context files, or audit artifacts.
	•	Decision: Enforce deterministic regex/token sanitization through `PiiMaskerFilter` and `LogSanitizer`, and apply sanitization before both `PersistentMemoryManager.saveContext(...)` writes and `loadContext(...)` reads alongside session-ID path traversal defenses.
	•	Consequences: Prevents accidental PII/CHD persistence inside local agent memory files and sanitized logs with minimal latency overhead. Runtime logging appender binding and Customer ID / PAN token coverage remain active hardening items (`EAF-US-011`).

2.5 ADR-005: Managed Harness Runtime & Legacy Agent Quarantine
	•	Status: APPROVED (Implemented)
	•	Context: Earlier prototypes contained five rigid sequential agent classes (`src/main/java/com/xbank/harness/agents/*` and `services/*`) throwing `UnsupportedOperationException` alongside the newer configuration-driven `AgentHarness`. Maintaining two competing Spring runtime graphs created ambiguous execution paths.
	•	Decision: Standardize on `AgentHarness` + `OpenFinanceWorkflowImpl` (registered in `TemporalConfig` and triggered by `IntentListener`) as the single active v3 runtime, deprecate legacy agent/service classes from Spring scanning, and enforce the boundary via `LegacyAgentQuarantineTest`.
	•	Consequences: Eliminates dual-runtime ambiguity while retaining historical reference classes until full deletion. Adding ArchUnit rules for domain isolation is tracked in `EAF-US-003`.

2.6 ADR-006: Memory Trust Scoring & Fail-Closed Runtime Configuration
	•	Status: APPROVED (Baseline Implemented)
	•	Context: Prompt-injection directives, credential exfiltration instructions, or private-key material written into cross-session agent memory create persistent Stored-XSS / context-poisoning risk; simultaneously, defaulting LLM keys or DB credentials in YAML risks accidental insecure production startup.
	•	Decision: Gate all `PersistentMemoryManager` writes with `MemoryTrustScorer` (recording a `[MEMORY_WRITE_BLOCKED]` marker instead of untrusted payloads) and enforce `RequiredRuntimeConfigValidator` so startup fails outside `local` and `test` profiles when required datasource or LLM endpoints/keys are missing.
	•	Consequences: Blocks known injection/secret patterns before long-term memory persistence and prevents unconfigured non-local startups. Encryption-at-rest for approved memory files remains P0 backlog (`EAF-US-010`).

