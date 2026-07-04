package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.core.harness.ToolDefinition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class Agent9SreReviewer implements ToolDefinition {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String getName() {
        return "agent9_sre_reviewer";
    }

    @Override
    public String getDescription() {
        return "Reviews OPF microservice LLDs with DORA and DevSecOps evidence, then produces SRE optimization, SLOs, JVM tuning, and Jira add-ons for the next SDLC release.";
    }

    @Override
    public String getInputSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "microserviceName": { "type": "string", "description": "Target OPF microservice." },
                    "peakTps": { "type": "number", "description": "Estimated peak TPS from Agent6." },
                    "availabilityTarget": { "type": "number", "description": "Availability target as percentage." },
                    "mttrMinutes": { "type": "number", "description": "Observed or target MTTR." },
                    "changeFailureRate": { "type": "number", "description": "Observed change failure rate from DORA metrics." },
                    "nebrasDataClass": { "type": "string", "description": "Nebras operational data class, e.g. API Hub, Ozone Connect, LFI critical, sandbox." },
                    "apiHubTrafficClass": { "type": "string", "description": "External API Hub traffic class or TPP/LFI flow type." },
                    "businessCriticality": { "type": "string", "description": "critical, high, medium, low." },
                    "dataSensitivity": { "type": "string", "description": "PII, CDE, ledger, consent, telemetry, or internal." },
                    "p95LatencyMs": { "type": "number", "description": "Observed or target p95 latency in milliseconds." },
                    "errorBudgetBurnRate": { "type": "number", "description": "Current burn-rate multiple, where 1.0 consumes budget on plan." }
                  },
                  "required": ["microserviceName"]
                }
                """;
    }

    @Override
    public String execute(JsonNode input) {
        String service = text(input, "microserviceName", "opf-domain-service");
        double peakTps = number(input, "peakTps", 500.0);
        double availability = number(input, "availabilityTarget", 99.9);
        double mttr = number(input, "mttrMinutes", 30.0);
        double cfr = number(input, "changeFailureRate", 0.05);
        String nebrasDataClass = text(input, "nebrasDataClass", "Nebras OPF operational report");
        String apiHubTrafficClass = text(input, "apiHubTrafficClass", "TPP to API Hub to LFI flow");
        String businessCriticality = text(input, "businessCriticality", "high");
        String dataSensitivity = text(input, "dataSensitivity", "regulated-lfi");
        double p95LatencyMs = number(input, "p95LatencyMs", peakTps >= 1500 ? 150.0 : 250.0);
        double burnRate = number(input, "errorBudgetBurnRate", 1.0);
        SizingDecision sizingDecision = sizeService(peakTps, availability, mttr, cfr, nebrasDataClass,
                apiHubTrafficClass, businessCriticality, dataSensitivity, p95LatencyMs, burnRate);

        ObjectNode output = MAPPER.createObjectNode();
        output.put("agent", "SRE Agent9");
        output.put("microserviceName", service);
        output.put("reviewSource", "Agent6 LLD + Agent7 DevSecOps evidence + DORA metrics");
        output.put("nebrasDataClass", nebrasDataClass);
        output.put("apiHubTrafficClass", apiHubTrafficClass);

        ObjectNode slos = output.putObject("slos");
        slos.put("availability", availability + "% monthly");
        slos.put("latency", peakTps >= 1500 ? "p95 <= 150ms, p99 <= 350ms" : "p95 <= 250ms, p99 <= 500ms");
        slos.put("observedOrTargetP95", p95LatencyMs + "ms");
        slos.put("errorBudget", availability >= 99.95 ? "tier-0 strict burn policy" : "standard burn-rate alerts");
        slos.put("reconciliationLag", "Silver Copy lag p95 <= 60 seconds");

        ObjectNode sizing = output.putObject("tShirtSizing");
        sizing.put("size", sizingDecision.size());
        sizing.put("score", sizingDecision.score());
        sizing.put("hldDecision", sizingDecision.hldDecision());
        ArrayNode sizingDrivers = sizing.putArray("drivers");
        for (String driver : sizingDecision.drivers()) {
            sizingDrivers.add(driver);
        }

        ObjectNode jvm = output.putObject("jvmOptimization");
        jvm.put("heap", peakTps >= 1500 ? "Set MaxRAMPercentage and test ZGC/G1 under container limits." : "Use G1 with explicit memory budget and allocation telemetry.");
        jvm.put("threading", "Bound request, mediator, and outbox executor pools separately.");
        jvm.put("observability", "Expose JVM, HTTP, database, outbox, mediator, and Silver Copy lag metrics.");

        ObjectNode sreAgents = output.putObject("sreAgentWorkflow");
        sreAgents.put("detect", "Correlate Nebras, API Hub, gateway, JVM, database, mediator, outbox, and Silver Copy golden signals.");
        sreAgents.put("triage", "Classify incident by customer impact, TPP/LFI/API Hub path, error-budget burn, and regulatory data exposure.");
        sreAgents.put("rca", "Build root-cause narrative from deploy diff, config diff, dependency health, traffic shift, and projection lag.");
        sreAgents.put("runbook", "Recommend remediation steps but require HITL before traffic isolation, rollback, data repair, or partner notification.");
        sreAgents.put("postmortem", "Create action items for reliability debt, architecture refactor, tests, dashboards, and DORA improvement.");

        ObjectNode openFinanceReadiness = output.putObject("openFinanceReadiness");
        openFinanceReadiness.put("apiHubFlow", "Instrument TPP -> API Hub -> LFI latency, auth, consent, throttling, and error semantics separately.");
        openFinanceReadiness.put("rateLimiting", "Model per-consumer and anonymous limits with deterministic 429 behavior, Redis-style distributed counters, and fail-open/closed decision recorded in HLD.");
        openFinanceReadiness.put("standardsMapping", "Attach Nebras Standards/Ozone Connect/API Hub version and endpoint mapping to every SLO and runbook.");
        openFinanceReadiness.put("goldenSignals", "Traffic, errors, latency, saturation, dependency health, reconciliation lag, and security-policy denials.");

        ArrayNode readiness = output.putArray("releaseReadinessChecks");
        readiness.add("Agent7 evidence bundle passed: SAST, SCA, secrets, SBOM, image, IaC, DAST/API, and policy checks.");
        readiness.add("Run load test at " + Math.round(peakTps * 1.3) + " TPS to cover Nebras plus HITL estimate headroom.");
        readiness.add("Verify rollback, mediator idempotency, outbox replay, and Silver Copy rebuild runbooks.");
        readiness.add("Record " + sizingDecision.size() + " HLD T-shirt size with Nebras evidence and SRE capacity headroom.");
        readiness.add("Block release if MTTR target exceeds " + mttr + " minutes without approved risk acceptance.");

        ArrayNode backlog = output.putArray("jiraAddOnsForNextRelease");
        backlog.add(jiraItem(service, "Add SLO burn-rate dashboard and alert routes", "SRE", cfr > 0.1 ? "High" : "Medium"));
        backlog.add(jiraItem(service, "Add outbox replay and Silver Copy rebuild drill", "Platform", "High"));
        backlog.add(jiraItem(service, "Tune JVM memory and bounded executors from load-test telemetry", "Backend", peakTps >= 1500 ? "High" : "Medium"));
        backlog.add(jiraItem(service, "Review DORA trend and change-failure remediation with Agent7", "DevSecOps", cfr > 0.1 ? "High" : "Low"));
        backlog.add(jiraItem(service, "Add Nebras/API Hub HLD T-shirt sizing evidence to product iteration", "Architecture", sizingDecision.score() >= 8 ? "High" : "Medium"));

        return output.toPrettyString();
    }

    private static ObjectNode jiraItem(String service, String summary, String owner, String priority) {
        ObjectNode item = MAPPER.createObjectNode();
        item.put("summary", service + ": " + summary);
        item.put("owner", owner);
        item.put("priority", priority);
        item.put("type", "SDLC_NEXT_RELEASE_REFACTOR");
        return item;
    }

    private static String text(JsonNode input, String field, String fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || value.asText().isBlank() ? fallback : value.asText();
    }

    private static double number(JsonNode input, String field, double fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || !value.isNumber() ? fallback : value.asDouble();
    }

    private static SizingDecision sizeService(double peakTps,
                                              double availability,
                                              double mttr,
                                              double cfr,
                                              String nebrasDataClass,
                                              String apiHubTrafficClass,
                                              String businessCriticality,
                                              String dataSensitivity,
                                              double p95LatencyMs,
                                              double burnRate) {
        int score = 0;
        List<String> drivers = new ArrayList<>();

        if (peakTps >= 5000) {
            score += 4;
            drivers.add("Peak TPS >= 5000 requires XL capacity and resilience review.");
        } else if (peakTps >= 2000) {
            score += 3;
            drivers.add("Peak TPS >= 2000 requires high-throughput load and saturation evidence.");
        } else if (peakTps >= 800) {
            score += 2;
            drivers.add("Peak TPS >= 800 requires medium load-test headroom.");
        } else if (peakTps >= 200) {
            score += 1;
            drivers.add("Peak TPS >= 200 requires standard load-test headroom.");
        }

        if (availability >= 99.99) {
            score += 2;
            drivers.add("Availability target >= 99.99% requires tier-0 SLO controls.");
        } else if (availability >= 99.95) {
            score += 1;
            drivers.add("Availability target >= 99.95% requires strict burn-rate policy.");
        }

        if (containsAny(businessCriticality, "critical", "tier-0", "payment", "consent")) {
            score += 2;
            drivers.add("Business criticality is high enough to require architecture office review.");
        } else if (containsAny(businessCriticality, "high", "tier-1")) {
            score += 1;
            drivers.add("Business criticality requires SRE sign-off.");
        }

        if (containsAny(dataSensitivity, "pii", "cde", "ledger", "financial", "consent", "regulated")) {
            score += 2;
            drivers.add("Regulated data sensitivity increases test, audit, and recovery scope.");
        }

        if (containsAny(nebrasDataClass, "api hub", "ozone", "lfi critical", "standards")) {
            score += 1;
            drivers.add("Nebras/API Hub evidence is part of the regulated open-finance path.");
        }

        if (containsAny(apiHubTrafficClass, "tpp", "external", "partner", "api hub")) {
            score += 1;
            drivers.add("External TPP/API Hub traffic requires partner-facing SLOs and throttling evidence.");
        }

        if (p95LatencyMs > 250) {
            score += 1;
            drivers.add("p95 latency above 250ms requires performance remediation before release.");
        }

        if (cfr > 0.1) {
            score += 1;
            drivers.add("Change failure rate above 10% adds DORA remediation scope.");
        }

        if (mttr > 60) {
            score += 1;
            drivers.add("MTTR above 60 minutes adds incident response and runbook scope.");
        }

        if (burnRate > 2.0) {
            score += 2;
            drivers.add("Error-budget burn rate above 2x requires release freeze or mitigation plan.");
        } else if (burnRate > 1.0) {
            score += 1;
            drivers.add("Error-budget burn rate above plan requires mitigation tracking.");
        }

        String size = score <= 1 ? "XS" : score <= 3 ? "S" : score <= 5 ? "M" : score <= 8 ? "L" : "XL";
        String decision = "Classify as " + size + " in the HLD and attach Nebras load, data sensitivity, SLO, and DORA drivers.";
        return new SizingDecision(size, score, decision, drivers);
    }

    private static boolean containsAny(String value, String... candidates) {
        String normalized = value == null ? "" : value.toLowerCase();
        for (String candidate : candidates) {
            if (normalized.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    private record SizingDecision(String size, int score, String hldDecision, List<String> drivers) {
    }
}
