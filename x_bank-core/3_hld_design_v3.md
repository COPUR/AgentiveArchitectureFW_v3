Part 3: High-Level Design (HLD) - X_Bank Agent-Native Architecture
3.1 Intent-Driven Multi-Agent Workflow
The multi-agent orchestrator operates as a stateful, long-running workflow system using Temporal + Apache Kafka (AWS MSK). Version 3.0 adds a decoupled Enterprise Context Architecture (ECA) pre-flight before the harness invokes any agent tool. ECA turns enterprise sources into an approved Context Profile and later receives a Context Evidence Pack from harness execution.

                  ┌──────────────────────────────┐

                  │        Jira Webhook          │

                  └──────────────┬───────────────┘

                                 │

                                 ▼

                  ┌──────────────────────────────┐

                  │      ECA CONTEXT PRE-FLIGHT  │

                  │  Registry/Profile/Policy/    │

                  │  Provenance/Evidence Pack    │

                  └──────────────┬───────────────┘

                                 │ Context Profile

                                 ▼

   ┌────────────────────────────────────────────────────────────┐

   │             COGNITIVE ORCHESTRATION HARNESS                │

   │                                                            │
   
   │            ┌───────────────────────────────┐               │
   
   │            │   Kong Agent Gateway & Security    │               │
   
   │            │   (Prompt Injection Filter &  │               │
   
   │            │    Semantic Vector Cache)     │               │
   
   │            └───────────────┬───────────────┘               │
   
   │                            │                               │
   
   │                            ▼                               │

   │   ┌───────────────┐          ┌───────────────┐             │

   │   │    Agent 1    │ ───────► │    Agent 2    │             │

   │   │  Ingestion &  │          │  Topology     │             │

   │   │  BIAN Mapping │          │  & LLD Schema │             │

   │   └───────────────┘          └───────┬───────┘             │

   │                                      │                     │

   │                                      ▼                     │

   │                              ┌───────────────┐             │

   │                              │    Agent 3    │             │

   │                              │  Compliance   │             │

   │                              │  Gate         │             │

   │                              └───────┬───────┘             │

   │                                      │ (If Valid)          │

   │                                      ▼                     │

   │   ┌───────────────┐          ┌───────────────┐             │

   │   │    Agent 5    │ ◄─────── │    Agent 4    │             │

   │   │  Cognitive    │          │  HITL Gov &   │             │

   │   │  Quality      │          │  Sign-offs    │             │

   │   └───────────────┘          └───────────────┘             │

   │                                                            │

   │   ┌───────────────┐          ┌───────────────┐             │

   │   │    Agent 6    │ ───────► │ ACL/Mediator  │             │

   │   │ OPF HLD/LLD   │          │ Bridge        │             │

   │   └───────┬───────┘          └───────┬───────┘             │

   │           │                          │                     │

   │           ▼                          ▼                     │

   │   ┌───────────────┐          ┌───────────────┐             │

   │   │ Agent 8 DATA  │ ◄─────── │ Agent 7       │             │

   │   │ Architect     │          │ DevSecOps     │             │

   │   └───────┬───────┘          └───────┬───────┘             │

   │           │                          │                     │

   │           └──────────────► ┌───────────────┐               │

   │                            │ Agent 9 SRE   │               │

   │                            │ Reviewer      │               │

   │                            └───────────────┘               │

   └────────────────────────────────────────────────────────────┘

*For a detailed programmatic view of this multi-agent state execution, please refer to the mandatory [Temporal Workflow Sequence Diagram](sequence_temporal_workflow_v3.puml).*

![Sequence Diagram](sequence_temporal_workflow_v3.svg)


3.2 Workflow States and Operational Logic
	•	State -1: [ECA Context Pre-flight]: Jira, Confluence, CMDB, Nebras, FINOS, policy, telemetry, and RACI sources are normalized into context requirements, evaluated through policy/provenance controls, and assembled into a task-scoped Context Profile for the harness.
	•	State 0: [Gateway Routing & Security]: Webhook hits the Kong Agent Gateway. The Security LLM layer scans for prompt injection. The Semantic Cache is checked to bypass full execution if this is a duplicated intent.
	•	State 1: [Jira Ingestion]: Ingestion of Jira backlog items. Agent 1 queries Confluence using Page ID references to retrieve storage formats, mapped via Model Cascades (SLM for simple parsing).
	•	State 2: [Doc & CMDB Context Assembly]: Agent 1 and Agent 2 assemble design contexts. Active topologies are extracted from CMDB GraphQL APIs to perform relational mapping.
	•	State 3: [Regulatory Validation & Graceful Degradation]: Agent 3 intercepts LLD schemas. Evaluates payloads for compliance via LLM cascades. If inference fails, it falls back to deterministic pgvector rules. Minor issues are auto-remediating; critical blocks trigger build failures. Memory writes are filtered to prevent Stored XSS.
	•	State 4: [Human-in-the-Loop & Verification]: Agent 4 maps permissions via Enterprise IdP, verifies voter roles (RBAC), and explicitly pauses the Temporal workflow pending mandatory human approval for sensitive architectural changes.
	•	State 5: [Slide Generation & Repo Sync]: Agent 4 compiles presentation decks and syncs approved architectural metadata to ArgoCD GitOps Git trees.
	•	State 6: [OPF Microservices Layer Architecture]: Agent 6 estimates load from Nebras reports and HITL inputs, designs OPF domain HLD/LLD boilerplate, creates ACL mappings, emits mediator/outbox contracts, defines Silver Copies, and proposes JVM/resilience settings.
	•	State 7: [Brand-Agnostic DevSecOps]: Agent 7 maps the technology stack and CMDB deployment destination to SAST, SCA, secrets, SBOM, IaC, image, DAST/API, policy, GitOps, and runtime evidence gates.
	•	State 8: [Regulated Data Architecture]: Agent 8 validates Agent6 LLDs against Jira/Confluence data bibles and defines data requirements, contracts, lifecycle, retention, lineage, and Silver Copy reconciliation rules for a regulated LFI.
	•	State 9: [SRE Review and Iteration Backlog]: Agent 9 reviews Agent6 LLDs and Agent7 evidence with DORA metrics, defines SLOs and JVM tuning, and creates next-release Jira add-ons for reliability debt.
	•	State 9.5: [Context Evidence Pack]: The harness, lifecycle hooks, approval workflow, quality gates, and OPF agents publish provenance, policy decisions, model/tool use, approvals, and metrics back into ECA so generated architecture artifacts remain auditable.
	•	State 10: [Zero Trust Incident Response (Kill Switch)]: If any agent behaves anomalously or breaches authorization, the CISO can trigger a hardware-level Kill Switch, instantly revoking the SPIFFE ID and freezing memory writes.
