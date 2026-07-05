package com.xbank.harness.core.economy;

import com.xbank.harness.observability.EpochTimestamp;
import com.xbank.harness.observability.W3cTraceContext;

import java.time.Instant;

public class AiEconomyRecord {
    private final Instant timestamp;
    private final long timestampEpochMillis;
    private final long timestampEpochSeconds;
    private final String traceparent;
    private final String traceId;
    private final String spanId;
    private final String sessionId;
    private final String agentId;
    private final String workItemReference;
    private final String operation;
    private final String modelProfileId;
    private final String modelName;
    private final int inputTokens;
    private final int outputTokens;
    private final int totalTokens;
    private final double estimatedCostUsd;
    private final String notes;

    public AiEconomyRecord(
            String sessionId,
            String agentId,
            String workItemReference,
            String operation,
            String modelProfileId,
            String modelName,
            int inputTokens,
            int outputTokens,
            double estimatedCostUsd,
            String notes) {
        this(sessionId, agentId, workItemReference, operation, modelProfileId, modelName, inputTokens, outputTokens,
                estimatedCostUsd, notes, null);
    }

    public AiEconomyRecord(
            String sessionId,
            String agentId,
            String workItemReference,
            String operation,
            String modelProfileId,
            String modelName,
            int inputTokens,
            int outputTokens,
            double estimatedCostUsd,
            String notes,
            W3cTraceContext traceContext) {
        EpochTimestamp epochTimestamp = EpochTimestamp.now();
        this.timestamp = epochTimestamp.instant();
        this.timestampEpochMillis = epochTimestamp.epochMillis();
        this.timestampEpochSeconds = epochTimestamp.epochSeconds();
        this.traceparent = traceContext == null ? null : traceContext.traceparent();
        this.traceId = traceContext == null ? null : traceContext.traceId();
        this.spanId = traceContext == null ? null : traceContext.parentId();
        this.sessionId = sessionId;
        this.agentId = agentId;
        this.workItemReference = workItemReference;
        this.operation = operation;
        this.modelProfileId = modelProfileId;
        this.modelName = modelName;
        this.inputTokens = Math.max(0, inputTokens);
        this.outputTokens = Math.max(0, outputTokens);
        this.totalTokens = this.inputTokens + this.outputTokens;
        this.estimatedCostUsd = Math.max(0.0, estimatedCostUsd);
        this.notes = notes;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public long getTimestampEpochMillis() {
        return timestampEpochMillis;
    }

    public long getTimestampEpochSeconds() {
        return timestampEpochSeconds;
    }

    public String getTraceparent() {
        return traceparent;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getSpanId() {
        return spanId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getAgentId() {
        return agentId;
    }

    public String getWorkItemReference() {
        return workItemReference;
    }

    public String getOperation() {
        return operation;
    }

    public String getModelProfileId() {
        return modelProfileId;
    }

    public String getModelName() {
        return modelName;
    }

    public int getInputTokens() {
        return inputTokens;
    }

    public int getOutputTokens() {
        return outputTokens;
    }

    public int getTotalTokens() {
        return totalTokens;
    }

    public double getEstimatedCostUsd() {
        return estimatedCostUsd;
    }

    public String getNotes() {
        return notes;
    }
}
