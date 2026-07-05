# Part 10: Agent RACI, Tech Stack, and Skill Matrix

## 10.1 Purpose

This matrix describes the Agent1-Agent10 operating model from a Bank-IT perspective. It clarifies who owns each agent's output, which technology stack supports it, and which knowledge skills the agent needs to operate inside a regulated LFI environment. It also identifies Enterprise Context Architecture (ECA) as a non-agent context layer that governs source authority, Context Profiles, policy/provenance decisions, and Context Evidence Packs before and after harness execution.

Project identity guardrail: these agents are employed by **EA-Agentive-Platform v3**. Open Finance/OPF appears here only as a regulated domain specialization and Center of Excellence skillset, mainly for Agent6-Agent10.

## 10.2 RACI Legend

- **R**: Responsible for producing or executing the work.
- **A**: Accountable for accepting the outcome and owning the decision.
- **C**: Consulted before the decision is finalized.
- **I**: Informed through Jira, Confluence, dashboard, release note, or CAB pack.

## 10.3 Bank-IT RACI Matrix

| Agent | Primary Deliverable | Business/Product | Enterprise Architecture | App Engineering | Data Office | DevSecOps/Platform | SRE/Ops | Security/Compliance | CAB/Governance |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Agent1 Ingestion and Context Collector | Approved requirement context, BIAN mapping, Jira/Confluence extraction | A | C | R | C | I | I | C | I |
| Agent2 Infrastructure and Topology | CMDB topology, LLD skeleton, database and integration map | I | A | R | C | C | C | C | I |
| Agent3 Regulatory Compliance Gate | Compliance decision, remediation, hard-stop, TRA trigger | I | C | C | C | C | I | A/R | I |
| Agent4 HITL Governance Facilitator | CAB/ARB sign-off flow, voter validation, approval evidence | C | C | I | C | I | C | C | A/R |
| Agent5 Architecture Quality Auditor | Semantic Triangle result, DORA signals, quality drift report | I | C | C | I | R | A | C | I |
| Agent10 Business Architect | Business capability, Nebras/API Hub/LFI map, gateway posture, FINOS traceability | A | R | C | C | C | C | C | I |
| Agent6 Open Finance Microservices Architect | OPF HLD/LLD, ACL mappings, mediator/outbox, Silver Copy, JVM guidance | I | A | R | C | C | C | C | I |
| Agent7 FullStack DevSecOps Engineer | Security evidence pipeline, deployment gates, CMDB destination controls | I | C | C | I | A/R | C | C | I |
| Agent8 DATA Architect | Data contracts, lifecycle, ABAC/provenance, projection/indexing, retention | C | C | C | A/R | I | C | C | I |
| Agent9 SRE Reviewer | SLOs, HLD T-shirt sizing, runbooks, JVM tuning, next-release Jira backlog | I | C | C | C | C | A/R | C | I |
| ECA Context Layer (non-agent) | Context Requirements Registry, Context Profile, policy/provenance gate, Context Evidence Pack | C | A/R | C | C | C | C | C | I |

## 10.4 Bank-IT Technology Stack Matrix

| Agent | Runtime and Framework | Bank-IT Integrations | Data and Event Stack | Security and Governance Controls | Observability and Evidence |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Agent1 Ingestion and Context Collector | Managed harness runtime, Managed Harness ToolDefinition, REST clients | Jira, Confluence storage-format XHTML, PRD templates, BIAN reference catalog | Kafka `arch-ingestion-topic`, JSON task DTOs, persistent memory context | Prompt-injection screening, PII masking, source provenance, approved-requirement gate | TraceLogger, ingestion audit, requirement-to-domain trace |
| Agent2 Infrastructure and Topology | Managed harness runtime, Hexagonal ports/adapters | Alfabet/CMDB GraphQL or REST, application portfolio, database catalog | Kafka `lld-generation-topic`, topology DTOs, PostgreSQL metadata | Zero-trust metadata rule, least-privilege CMDB access, topology drift checks | Topology diff, CMDB confidence score, LLD generation trace |
| Agent3 Regulatory Compliance Gate | Managed harness runtime, deterministic fallback state machine | Regulatory rule library, CISO controls, policy-as-code, build pipeline | PostgreSQL pgvector/Qdrant, compliance vector index, `compliance-alerts` | CBUAE, PCI-DSS, GDPR, FAPI2, memory write filters, hard-stop, TRA trigger | Compliance decision log, rule hit evidence, remediation audit |
| Agent4 HITL Governance Facilitator | Managed harness runtime, Temporal signal handling | Jira, CAB/ARB workflow, Enterprise IdP, RBAC groups, approval boards | Temporal durable state, `arch-governance-audit`, approval metadata | OIDC/RBAC validation, segregation of duties, approval quorum, legal hold evidence | CAB pack, approval trail, rejected/approved task status |
| Agent5 Architecture Quality Auditor | Managed harness runtime, quality services, test harness | GitHub, CI checks, Confluence specs, implementation repository | DORA telemetry, semantic comparison artifacts, quality events | Drift gate, branch protection input, anonymized team metrics | Semantic Triangle report, DORA dashboard, workload amplification metrics |
| Agent10 Business Architect | Spring Boot ToolDefinition, business architecture prompt contract | Nebras API specs, API Hub, Ozone Connect, FINOS, product roadmap, Jira epics | `business-architecture-events`, HLD handoff JSON, capability map | HITL Front Deployed Engineer gate, FINOS control traceability, gateway policy approval | Business capability trace, stakeholder map, HLD decision log |
| Agent6 Open Finance Microservices Architect | Managed ToolDefinition, Hexagonal DDD, Maven | Nebras reports, HITL estimates, CMDB downstreams, ACL/Mediator layer | Kafka/outbox, mediator commands, Silver Copy events, PostgreSQL/Flyway | Bounded context guardrails, idempotency, compensating action, FAPI2/mTLS/DPoP posture | HLD/LLD output, load estimate, JVM/resilience recommendation |
| Agent7 FullStack DevSecOps Engineer | Spring Boot ToolDefinition, GitOps pipeline model | CMDB deployment destination, GitHub Actions/Jenkins/GitLab/Azure DevOps, ArgoCD/OpenShift/Kubernetes | SBOM, provenance, artifact metadata, IaC manifests | SAST, SCA, secrets scan, license policy, container scan, DAST/API, policy-as-code | Release evidence bundle, deployment gate status, risk acceptance record |
| Agent8 DATA Architect | Spring Boot ToolDefinition, DDD data-contract model | Jira/Confluence data bibles, data owner workflow, privacy office, downstream consumers | PostgreSQL, JPA/Flyway, transactional outbox, Silver Copy projections, event schemas | Data classification, ABAC, field-level readRole/writeRole, provenance, retention, legal hold | Data contract pack, lineage, projection readiness, reconciliation-lag SLI |
| Agent9 SRE Reviewer | Spring Boot ToolDefinition, SRE policy model | Nebras operational data, DORA metrics, Agent7 evidence, runtime platform | SLO telemetry, JVM metrics, API Hub traffic class, Silver Copy lag, Kafka backlog | Error budget policy, rollback gate, HITL for traffic isolation/data repair, production readiness | SLO dashboard, HLD T-shirt size, RCA/runbook, Jira refactor backlog |
| ECA Context Layer (non-agent) | Managed service boundary or platform service, Context Profile assembler, policy/provenance adapters | Jira, Confluence, CMDB/Alfabet, Nebras, FINOS, policy stores, data catalog, telemetry, RACI source | PostgreSQL metadata, pgvector/Qdrant retrieval, Redis semantic cache, Kafka `context-architecture-events`, PROV-O-style lineage | ABAC, DLP, source allow-list, freshness SLO, trust score, prompt-injection screening, memory read/write policy | Context Evidence Pack, provenance graph, context quality metrics, policy decision log |

## 10.5 Knowledge Skills and Buzzwords

| Agent | Knowledge Skills | Bank-IT Buzzwords |
| :--- | :--- | :--- |
| Agent1 Ingestion and Context Collector | Jira/Confluence parsing, PRD decomposition, BIAN mapping, requirement traceability, storage-format XHTML, RAG hygiene, context packaging | Golden source, traceability, backlog intelligence, intent extraction, requirement hygiene |
| Agent2 Infrastructure and Topology | CMDB/Alfabet modeling, application topology, database decomposition, API dependency maps, LLD schema generation, integration patterns, cloud landing-zone awareness | Topology-as-code, dependency graph, service catalog, operational topology, drift detection |
| Agent3 Regulatory Compliance Gate | CBUAE Open Finance, PCI-DSS, GDPR, FAPI2, DLP, pgvector rules, policy-as-code, deterministic fallback, TRA preparation | deterministic compliance breaker, compliance hard-stop, zero trust, memory write filter, fail closed |
| Agent4 HITL Governance Facilitator | CAB/ARB process, OIDC/RBAC, segregation of duties, approval workflow, audit evidence, stakeholder orchestration, regulated change management | HITL, four-eyes principle, approval quorum, governance pack, auditable decision |
| Agent5 Architecture Quality Auditor | Semantic Triangle checks, DORA metrics, CI quality gates, source/spec reconciliation, test coverage, anonymized productivity analytics, delivery bottleneck analysis | Spec drift, DORA, quality telemetry, workload amplification, engineering health |
| Agent10 Business Architect | OPF business capability modeling, Nebras API domains, TPP/API Hub/LFI flows, FINOS FDC3/CDM/CALM, Envoy gateway policy, value streams, product-control traceability | Capability map, value stream, API Hub, Ozone Connect, architecture-as-code, business traceability |
| Agent6 Open Finance Microservices Architect | Managed harness runtime, Hexagonal DDD, ACL, mediator, CQRS/outbox, saga, Silver Copy, JVM tuning, resilience patterns | Bounded context, ports and adapters, anti-corruption layer, idempotency, operational excellence |
| Agent7 FullStack DevSecOps Engineer | CI/CD, GitOps, SBOM, SAST/SCA, container/IaC scanning, secrets management, policy-as-code, release gates, cloud deployment targets | Shift-left, secure supply chain, DevSecOps evidence, paved road, compliance by design |
| Agent8 DATA Architect | Data lifecycle, database-per-service, data contracts, lineage, ABAC, field-level provenance, retention/legal hold, projection indexing, privacy engineering | Data product, lineage, consent-aware data, Silver Copy, regulated LFI data lifecycle |
| Agent9 SRE Reviewer | SLO/error budgets, golden signals, DORA, JVM/runtime tuning, runbooks, RCA, incident response, capacity planning, HLD T-shirt sizing | Production readiness, burn rate, toil reduction, MTTR, reliability backlog, resilience engineering |
| ECA Context Layer (non-agent) | Context taxonomy, source authority, retrieval governance, SKOS-style vocabulary, PROV-O-style lineage, context quality metrics, policy-as-code, trust scoring | Context Profile, evidence pack, context pre-flight, source authority, provenance graph, freshness SLO |

## 10.6 Cross-Agent Bank-IT Guardrails

- Every agent has a bounded role, allowed tools, memory scope, escalation path, and stop condition.
- Every agent task must consume an approved ECA Context Profile rather than raw enterprise source dumps.
- Sensitive actions require HITL approval before external side effects, deployment, traffic isolation, rollback, data repair, or partner/regulator notification.
- Memory writes must be sanitized, classified, trust-scored, and protected against stored prompt injection.
- Agent traffic must pass through gateway, mesh, and policy controls using least privilege and continuous authorization.
- Long-running workflows must use durable state through Temporal and event isolation through Kafka/MSK topics.
- Release evidence must be attached to Jira or CAB artifacts, not left as transient pipeline logs.
- Every agent can discuss opened Jira work and prepare follow-up, assignment, commitment, link, blocker, or status updates through governed Jira tools; real Jira mutation requires the correct permission and external adapter submission.
- Incoming Jira work must be classified before routing so project containers, initiatives, epics, stories, tasks, bugs, incidents, changes, risks, spikes, and tech-debt items receive the correct owner, parent, and evidence expectations.
- Context Evidence Packs must preserve source provenance, policy decisions, HITL references, tool/model runs, generated artifact hashes, and quality metrics.

## 10.7 Agent-FTE Employment Contract

Every Agent-FTE is employed by the platform through an explicit operating contract, not by implicit prompt behavior.

| Contract Element | Required Definition |
| :--- | :--- |
| Role and scope | Named Agent-FTE role, bounded specialization, allowed work-item types, and excluded decisions. |
| Accountable human | RACI owner who accepts the artifact, risk posture, and downstream commitment. |
| Allowed tools | ToolDefinitions, Jira mutation rights, memory scope, data sources, and external side effects. |
| Context requirement | Approved ECA `ContextProfile` with authority, classification, freshness, trust score, and provenance. |
| Economy policy | Token, cost, model-profile, quota, entitlement, and budget-block behavior. |
| Promotion route | Versioned skill pack, benchmark evidence, CAB/ARB approval, canary assignment, and rollback pointer. |
| Evidence duty | W3C trace id, epoch event time, model/tool runs, cost record, generated artifact hash, and HITL references. |

![Agent-FTE Operating Model](agent_fte_operating_model_v3.svg)

## 10.8 Skill Improvement Gates

Agent skills improve through governed skill packs and tool contracts. A skill update can change prompts, tool schemas, model-routing policy, pattern-library references, evaluation data, or acceptance thresholds. It cannot bypass context, security, budget, or HITL policy.

| Gate | CEC Meaning | Engineering Evidence |
| :--- | :--- | :--- |
| Offline evaluation | The skill improves accepted outcomes before it reaches active work. | Replayed Jira tasks, benchmark score, regression failures, and output-quality deltas. |
| Threat and policy review | New skills do not widen prompt-injection, data leakage, CDE, PII, or source-provenance risk. | Threat model, policy hits, masking checks, and memory-write decision log. |
| Economy review | Skill promotion improves yield, not only raw capability. | Cost per accepted outcome, latency, context pressure, model-route choice, and budget exceptions. |
| Agent4 approval | Humans remain accountable for skill changes that affect production guardrails. | CAB/ARB approval, RACI owner, canary scope, rollback point, and Jira evidence. |
| Canary and rollback | Skill packs are promoted gradually and can be reversed. | Canary Jira epics, evidence-pack monitoring, version registry, and previous-pack restore path. |

![Agent Skill Gates](agent_skill_gates_v3.svg)
