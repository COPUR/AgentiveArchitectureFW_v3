# AI Economics and Agent Economy - EA-Agentive-Platform v3

## 1. Executive Decision

EA-Agentive-Platform v3 should move toward an **AI Economy Control Plane** inside the managed harness, not a mandatory central prompt optimizer agent in the synchronous model path.

The implemented direction is:

- Deterministic context compilation before model calls.
- Token and cost estimation before provider invocation.
- Model-profile routing using quality, benchmark, economy, latency, and context-window signals.
- Budget gates enforced by `AgentHarness` before every model call.
- Agent economy records tied to session, agent, model profile, and Jira/work item reference.

This keeps the platform model agnostic and avoids turning prompt optimization into a single point of failure.

## 2. Current Implementation

| Capability | Implemented Component | Current State |
| --- | --- | --- |
| Prompt/context control | `PromptContextCompiler` | Deterministically compacts prior memory before a task. |
| Token estimation | `TokenEstimator` | Estimates prompt, tool schema, tool-call, and text-output demand using provider-neutral heuristics. |
| Model economy routing | `ModelSelector` | Scores eligible model profiles and includes projected cost in the selected route reason. |
| Budget policy | `AgentConfiguration` | Adds `maxInputTokens`, `maxOutputTokens`, `maxTotalTokens`, and `maxEstimatedCostUsd`. |
| Runtime enforcement | `AgentHarness` | Blocks model calls when estimated input, total tokens, context window, or cost exceeds policy. |
| Agent economy ledger | `AiEconomyLedger` | Records `MODEL_CALL` and `MODEL_BUDGET_BLOCK` events in memory. |
| Work-item attribution | `ManagedHarnessWorkflowImpl` | Sets `workItemReference` from Jira key or task id before execution. |

## 3. Estimation Model

The first estimation model is intentionally simple and auditable:

```text
estimated_input_tokens =
  tokens(system_prompt)
  + tokens(compiled_task_context)
  + tokens(enabled_tool_names_descriptions_and_schemas)

planned_total_tokens =
  estimated_input_tokens
  + maxOutputTokens

estimated_cost_usd =
  planned_total_tokens / 1000
  * selected_model_profile.costPer1kTokensUsd
```

This is a governance estimate, not a billing reconciliation. Provider-native usage fields should later be captured by each adapter and compared against this estimate.

![Agent Economy and ROI Diagram](agent_economics_roi_v3.svg)

### 3.1 Draft Unit-Economics Example

The numbers below are planning examples, not vendor price commitments. The purpose is to show how the platform should estimate and govern work before model calls execute.

| Work Type | Typical Agent Route | Token Shape | Economy Control | ROI Signal |
| --- | --- | --- | --- | --- |
| ADR draft | Agent10 + Agent6 + Agent4 | Medium prompt, low tool fan-out, one or two model calls | Use mid-tier model unless risk/compliance complexity requires frontier reasoning. | Cost per accepted ADR and review time saved. |
| HLD/LLD package | Agent10 -> Agent6 -> Agent7/8/9 | Larger context, multiple tool calls, more evidence attachments | Pre-flight forecast at Jira epic level, then per-task budget gates. | Cost per accepted HLD/LLD, rework avoided, and downstream ticket quality. |
| Compliance hard-stop | Agent3 + deterministic fallback | Small to medium prompt, high policy value | Prefer deterministic checks first; model call only for ambiguity. | Risk avoided and time from finding to TRA/remediation. |
| Evidence pack refresh | ECA + Agent5 + Agent7/8/9 | Reuses prior context and tool outputs | Prefer cache/reuse route and block full re-analysis unless source changed. | Evidence reuse ratio and audit-preparation time saved. |
| SRE readiness review | Agent9 + telemetry tools | Medium prompt with metrics/tool fan-out | Use model profile with strong summarization and reliability reasoning; cap iterations. | SLO coverage, runbook completeness, and production-readiness defects avoided. |

### 3.2 Agent-FTE Economics Formula

```text
agent_fte_unit_cost =
  model_call_cost
  + retrieval_and_tool_cost
  + orchestration_compute_cost
  + human_review_cost

agent_fte_unit_return =
  review_time_saved
  + rework_avoided
  + risk_avoidance_value
  + evidence_reuse_value
  + cycle_time_value

agent_fte_roi =
  (agent_fte_unit_return - agent_fte_unit_cost)
  / agent_fte_unit_cost
```

The platform should report this by work item, agent, domain line, and release train. The most credible executive metric is not the cheapest prompt; it is the lowest governed cost for an accepted architecture outcome.

## 4. Agent Economy Dimensions

The platform should track economics by **agent work performed**, not only by API request:

| Dimension | Why It Matters |
| --- | --- |
| Agent id | Compares Agent6-Agent10 cost and value by specialization. |
| Jira/work item | Enables chargeback, showback, and cost-per-accepted-deliverable. |
| Model profile | Compares GPT, Claude, Gemini, local vLLM, and future profiles fairly. |
| Tool fan-out | Captures hidden workload amplification from agent loops and retrieval calls. |
| Evidence reuse | Shows ROI when prior ADRs, threat models, and evidence packs reduce new spend. |
| Quality outcome | Prevents optimizing only for cheapest tokens when architecture quality drops. |

## 5. Prompt Optimizer Decision

Do **not** make a prompt optimizer agent mandatory in the synchronous model-call path.

Reason:

- It can become a single point of failure.
- It can add latency before every model call.
- It may centralize prompt authority in a probabilistic component.
- It can hide policy decisions that should remain deterministic and auditable.

Recommended pattern:

- Keep `PromptContextCompiler` as deterministic harness code.
- Add a future **Prompt Optimization Advisor** as an optional, horizontally scalable advisory component.
- Let the advisor propose prompt-pack changes, cache candidates, route hints, and compression rules.
- Require versioned prompt packs, evaluation results, and architecture approval before advisor recommendations become default.
- Bypass advisor output when it fails, times out, or conflicts with policy.

## 6. SPOF Mitigation

If a prompt optimizer/advisor is added later, apply these controls:

- Stateless runtime with multiple replicas.
- Circuit breaker and timeout.
- Fallback to deterministic `PromptContextCompiler`.
- Versioned prompt-pack registry with rollback.
- Evaluation gate before promoting optimized prompts.
- Separate policy gate: optimizer cannot override max tokens, max cost, HITL, security, or context-source rules.
- Ledger event for every optimization recommendation and accepted prompt-pack version.

## 7. ROI Measures

AI ROI should be described as **economic yield per governed architecture outcome**, not only token savings.

Recommended measures:

- Cost per accepted ADR.
- Cost per completed HLD/LLD package.
- Cost per evidence pack generated.
- Architecture cycle time reduction.
- Rework avoided by quality gates.
- Risk findings caught before implementation.
- Reused evidence packs as percentage of total context.
- Model-cost savings from local/SLM/cached routes.
- Human review time saved while preserving HITL decisions.

## 7.1 CEC ROI Dashboard

| Metric | Definition | Target Behavior |
| --- | --- | --- |
| Cost per accepted ADR | AI and tool spend divided by ADRs accepted without major rework. | Should fall as skill packs and evidence reuse mature. |
| Cost per accepted HLD/LLD | AI and tool spend divided by accepted HLD/LLD packages. | Should be segmented by complexity and domain. |
| Cost per risk avoided | AI and tool spend divided by validated pre-build risk findings. | Should be interpreted with risk severity, not raw count. |
| Evidence reuse ratio | Reused approved context/evidence divided by total context used. | Should increase without causing stale-context drift. |
| Budget block rate | Blocked model calls divided by attempted model calls. | Too low may indicate weak controls; too high may indicate unrealistic budgets. |
| Model mix efficiency | Percentage routed to cache, SLM/local, mid-tier, and frontier models. | Frontier usage should be justified by complexity and quality need. |
| Human approval efficiency | HITL decision time and rejection/rework rates. | Should improve through better context packs and clearer decision records. |

## 7.2 Recommended Actions

1. Persist `AiEconomyLedger` events and expose them as a governed metering table.
2. Add a Jira epic budget forecast before long-running Temporal workflows start.
3. Add provider-native usage reconciliation in every `LlmProvider` adapter.
4. Add semantic-cache hit/miss and estimated-savings events.
5. Add dashboard slices for agent, work item, model profile, domain line, and release train.
6. Promote prompt optimization as an advisory skill workflow, not a synchronous dependency.
7. Require economy evidence in CEC/CAB packs when agent work materially affects delivery scope, risk, or cost.

## 8. Refactor Backlog

Priority 0:

- Persist `AiEconomyLedger` events to a governed metering store.
- Emit AI economy metrics to Dynatrace or CloudWatch.
- Add provider-native token usage reconciliation in `RestLlmProvider` and future native adapters.
- Add hard startup validation for model profile endpoint/API key outside local profile.

Priority 1:

- Add semantic cache hit/miss accounting and estimated savings.
- Add route-quality feedback so model selection can compare cost against accepted output quality.
- Add per-agent and per-work-item budget policies loaded from YAML or policy store.
- Add prompt-pack version ids to the economy ledger.

Priority 2:

- Add optional Prompt Optimization Advisor as an offline/advisory workflow.
- Add model cascade policies: deterministic rule, cache, local/SLM profile, frontier profile, human review.
- Add dashboard views for cost per Jira epic, cost per agent, cost per accepted architecture decision, and cost per evidence pack.
- Add budget forecasting for long-running Temporal workflows before execution starts.

## 9. Interview-Ready Explanation

The economics story is:

> We do not let Agent-FTEs spend unlimited inference budget. The harness estimates token demand before every model call, selects from a model-agnostic catalog, blocks execution when cost or context budgets are exceeded, and records the economics by Jira work item. Prompt optimization is not a central runtime dependency; deterministic context compilation is in the harness, and future optimizer agents are advisory and bypassable. That gives us FinOps control, regulatory evidence, and model freedom without creating a new bottleneck.
