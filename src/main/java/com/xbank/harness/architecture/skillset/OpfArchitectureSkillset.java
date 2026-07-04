package com.xbank.harness.architecture.skillset;

import java.util.List;
import java.util.stream.Collectors;

public final class OpfArchitectureSkillset {

    private static final List<AgentivePattern> PATTERNS = List.of(
            new AgentivePattern(
                    "hexagonal-ddd",
                    "Hexagonal Architecture with Domain-Driven Design",
                    "Keep OPF domain rules inside aggregates and expose them through application ports.",
                    "Agent6 uses this as the default Spring Boot microservice skeleton: domain, application, adapter-in, adapter-out, and infrastructure packages.",
                    List.of("No framework annotations in domain model", "Application services own transactions", "Adapters translate external models")),
            new AgentivePattern(
                    "anti-corruption-layer",
                    "Anti-Corruption Layer",
                    "Protect the OPF domain model from legacy, CMDB, Nebras, Jira, Confluence, or downstream vocabulary.",
                    "Agent6 places ACL ports between Agent-FTE harness output, OPF microservices, and mediator commands.",
                    List.of("Canonical domain commands", "Schema translation tests", "Source provenance on every mapping")),
            new AgentivePattern(
                    "mediator",
                    "Mediator",
                    "Coordinate cross-domain commands without letting OPF services call each other directly.",
                    "Agent6 emits mediator commands and events for downstream aggregates while keeping each OPF service autonomous.",
                    List.of("No direct database joins across services", "Command idempotency", "Compensating workflow hooks")),
            new AgentivePattern(
                    "cqrs-outbox",
                    "CQRS with Transactional Outbox",
                    "Separate command handling from query read models and publish durable events after committed writes.",
                    "Agent6 creates outbox topics and Silver Copy refresh events for OPF domains.",
                    List.of("Outbox table per service", "At-least-once event handlers", "Idempotent read model updates")),
            new AgentivePattern(
                    "saga-consistency",
                    "Saga with Compensating Actions",
                    "Coordinate distributed business transactions while keeping every OPF microservice autonomous.",
                    "Agent6 emits orchestration steps, Agent8 defines event data contracts, and Agent9 verifies rollback and replay drills.",
                    List.of("Explicit compensation steps", "Idempotent commands", "State transition events")),
            new AgentivePattern(
                    "database-per-service",
                    "Database per Service",
                    "Prevent cross-domain coupling by making every microservice own its write model and schema migrations.",
                    "Agent8 blocks direct database access across OPF domains and requires API, event, or Silver Copy integration paths.",
                    List.of("No shared transactional schema", "Migration-backed schema changes", "Published data contract per service")),
            new AgentivePattern(
                    "event-sourced-audit",
                    "Event-Sourced Audit Trail",
                    "Preserve regulated business state transitions as immutable evidence that can rebuild projections.",
                    "Agent8 uses domain events for lineage, Silver Copy rebuilds, and LFI audit reconstruction.",
                    List.of("Append-only event stream", "Schema version on events", "Replay runbooks")),
            new AgentivePattern(
                    "silver-copy",
                    "Silver Copy Read Model",
                    "Maintain governed operational copies for analytics, reporting, and resilience without exposing source-of-record tables.",
                    "Agent6 and Agent8 define Silver Copies with retention, lineage, trust scores, and reconciliation checks.",
                    List.of("Lineage metadata", "PII minimization", "Reconciliation lag SLO")),
            new AgentivePattern(
                    "field-level-provenance-access",
                    "Field-Level Provenance and Access",
                    "Track who changed regulated fields and enforce read/write role controls per data attribute.",
                    "Agent8 applies provenance, consent-cached ABAC, readRole/writeRole, masking, and source stamps to OPF data contracts.",
                    List.of("Server-stamped provenance", "Field read/write roles", "Consent TTL and revocation")),
            new AgentivePattern(
                    "projection-indexing-plan",
                    "Projection and Indexing Plan",
                    "Make regulated query surfaces explicit, testable, and bounded by indexed fields and projection readiness.",
                    "Agent8 converts Jira/Confluence data bibles into queryable Silver Copies with filter, sort, pagination, and lag semantics.",
                    List.of("Reject non-indexed filters", "Projection readiness state", "Typed projection tables")),
            new AgentivePattern(
                    "circuit-breaker-bulkhead-backpressure",
                    "Circuit Breaker, Bulkhead, and Backpressure",
                    "Contain downstream failures and load spikes before they amplify through autonomous workflows.",
                    "Agent6 and Agent9 size concurrency limits from Nebras reports, HITL estimates, and DORA/SRE signals.",
                    List.of("Per-downstream timeout budget", "Queue depth alarms", "Fail-closed for regulated operations")),
            new AgentivePattern(
                    "data-mapper-repository",
                    "Data Mapper and Repository",
                    "Keep persistence schemas independent from OPF domain objects.",
                    "Agent8 uses explicit mappers for JPA entities, event payloads, data contracts, and regulated records.",
                    List.of("Database-per-service", "Migration-backed schema changes", "No raw PII in logs or memory")),
            new AgentivePattern(
                    "devsecops-gated-delivery",
                    "DevSecOps Gated Delivery",
                    "Treat delivery as a policy-governed evidence pipeline, not a best-effort CI script.",
                    "Agent7 maps technology stacks and CMDB destinations to SAST, SCA, SBOM, IaC, container, DAST, policy, and runtime controls.",
                    List.of("Quality gate hard stops", "Secrets never leave vault-backed flows", "Evidence attached to release tickets")),
            new AgentivePattern(
                    "sre-error-budget-review",
                    "SRE Error Budget Review",
                    "Use SLOs, DORA signals, and operational telemetry to decide release readiness and refactor backlog.",
                    "Agent9 reviews Agent6 LLDs and Agent7 delivery plans, then creates Jira-ready reliability add-ons.",
                    List.of("Availability and latency SLOs", "Error budget burn alerts", "Next-release refactor cards")),
            new AgentivePattern(
                    "sre-agent-runbook-rca",
                    "SRE Agent Runbook and RCA Loop",
                    "Use agentic SRE workflows for alert triage, root-cause analysis, runbook execution, postmortems, and backlog creation.",
                    "Agent9 turns Nebras and runtime evidence into SLOs, runbooks, HLD T-shirt sizing, and Jira iteration add-ons.",
                    List.of("Golden signals", "Human-approved remediation", "Postmortem action ownership")),
            new AgentivePattern(
                    "nebras-opf-tshirt-sizing",
                    "Nebras OPF T-Shirt Sizing",
                    "Translate open-finance telemetry, criticality, and data sensitivity into HLD implementation size.",
                    "Agent9 classifies each OPF microservice as XS, S, M, L, or XL using load, availability, criticality, DORA, and data-risk drivers.",
                    List.of("Sizing rationale in HLD", "Capacity headroom", "Reliability and compliance drivers")),
            new AgentivePattern(
                    "open-finance-api-hub",
                    "Open Finance API Hub Mapping",
                    "Map TPP, API Hub, and LFI responsibilities to Standards APIs, Ozone Connect APIs, and internal OPF domains.",
                    "Agent10 clarifies business capability ownership before Agent6 designs the microservice boundary.",
                    List.of("TPP/LFI/API Hub stakeholder map", "Nebras version alignment", "Consent and intent traceability")),
            new AgentivePattern(
                    "envoy-data-plane-governance",
                    "Envoy-Style Data Plane Governance",
                    "Treat gateway and service-mesh policies as versioned API contracts with explicit route, auth, rate-limit, and rollout controls.",
                    "Agent10 frames business flows as gateway policies that Agent7 can enforce and Agent9 can observe.",
                    List.of("xDS-style versioned config", "External authz and rate limits", "Canary and rollback policies")),
            new AgentivePattern(
                    "finos-business-architecture",
                    "FINOS Business Architecture Alignment",
                    "Use open financial services standards to express capabilities, domain models, interoperability, controls, and architecture as code.",
                    "Agent10 maps OPF initiatives to FINOS FDC3, CDM, Waltz, CCC, CALM, TRAC D.A.P., and AI governance concerns.",
                    List.of("Capability and value-stream map", "Standard domain vocabulary", "Control evidence and model governance")));

    private OpfArchitectureSkillset() {
    }

    public static List<AgentivePattern> allPatterns() {
        return PATTERNS;
    }

    public static String summarizeForPrompt() {
        return PATTERNS.stream()
                .map(pattern -> pattern.key() + ": " + pattern.intent())
                .collect(Collectors.joining("\n"));
    }

    public static List<String> sourceReferences() {
        return List.of(
                "https://github.com/iluwatar/java-design-patterns",
                "https://github.com/devsecops/awesome-devsecops",
                "https://github.com/hahwul/DevSecOps",
                "https://github.com/praveensirvi1212/DevSecOps-project",
                "https://github.com/devopsbulletin/devops-roadmap",
                "https://github.com/microservices-patterns/ftgo-application",
                "https://github.com/mfornos/awesome-microservices",
                "https://github.com/rodrigorodrigues/microservices-design-patterns",
                "https://github.com/sqshq/piggymetrics",
                "https://github.com/quantmind/awesome-open-finance",
                "https://github.com/OpenBankProject/OBP-API",
                "https://github.com/finos",
                "https://github.com/last9/awesome-sre-agents",
                "https://github.com/dastergon/awesome-sre",
                "https://github.com/envoyproxy/envoy",
                "https://github.com/ozoneapi/nebras-api-specs");
    }
}
