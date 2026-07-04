package com.xbank.harness.core.harness;

import com.fasterxml.jackson.databind.JsonNode;
import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;
import com.xbank.harness.observability.TokenTracker;
import com.xbank.harness.observability.TraceLogger;
import org.springframework.stereotype.Component;

@Component
public class ObservabilityLifecycleHooks implements HarnessLifecycleHooks {

    private final TraceLogger traceLogger;
    private final TokenTracker tokenTracker;

    public ObservabilityLifecycleHooks(TraceLogger traceLogger, TokenTracker tokenTracker) {
        this.traceLogger = traceLogger;
        this.tokenTracker = tokenTracker;
    }

    @Override
    public void beforeToolCall(AgentHarnessExecutionContext context, ToolDefinition tool, JsonNode input) {
        traceLogger.logTrace("AgentHarness", "Model requested tool: " + tool.getName() + ecaTraceSuffix(context)
                + " with args: " + input.toString());
        // Rough estimate of tokens used for prompt and tool call generation
        tokenTracker.trackTokens("ToolCall_Generation", 150);
    }

    @Override
    public void beforeToolCall(ToolDefinition tool, JsonNode input) {
        traceLogger.logTrace("AgentHarness", "Model requested tool: " + tool.getName() + " with args: " + input.toString());
        // Rough estimate of tokens used for prompt and tool call generation
        tokenTracker.trackTokens("ToolCall_Generation", 150); 
    }

    @Override
    public void afterToolCall(AgentHarnessExecutionContext context, ToolDefinition tool, String result) {
        String safeResult = result == null ? "" : result;
        traceLogger.logTrace("AgentHarness", "Tool " + tool.getName() + " executed successfully" + ecaTraceSuffix(context)
                + ". Result snippet: " + (safeResult.length() > 50 ? safeResult.substring(0, 50) + "..." : safeResult));

        // Rough estimate of tokens consumed by the tool's result text
        int resultTokens = safeResult.length() / 4;
        tokenTracker.trackTokens("ToolCall_Result", resultTokens);
    }

    @Override
    public void afterToolCall(ToolDefinition tool, String result) {
        traceLogger.logTrace("AgentHarness", "Tool " + tool.getName() + " executed successfully. Result snippet: " + 
                (result.length() > 50 ? result.substring(0, 50) + "..." : result));
        
        // Rough estimate of tokens consumed by the tool's result text
        int resultTokens = result.length() / 4; 
        tokenTracker.trackTokens("ToolCall_Result", resultTokens);
    }

    private String ecaTraceSuffix(AgentHarnessExecutionContext context) {
        if (context == null || !context.hasContextProfile()) {
            return "";
        }

        ContextToolPolicyResult policyCheckResult = context.getPolicyCheckResult();
        String decision = policyCheckResult == null || policyCheckResult.getDecision() == null
                ? "PENDING"
                : policyCheckResult.getDecision().name();
        String evidenceRefs = context.getEvidencePackReferences().isEmpty()
                ? "none"
                : String.join(",", context.getEvidencePackReferences());
        return " [contextProfileId=" + context.getContextProfileId()
                + ", policyDecision=" + decision
                + ", evidencePacks=" + evidenceRefs + "]";
    }
}
