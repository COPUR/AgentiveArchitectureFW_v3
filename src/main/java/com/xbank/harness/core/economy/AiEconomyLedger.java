package com.xbank.harness.core.economy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
public class AiEconomyLedger {
    private static final Logger LOGGER = LoggerFactory.getLogger(AiEconomyLedger.class);

    private final Queue<AiEconomyRecord> records = new ConcurrentLinkedQueue<>();

    public void record(AiEconomyRecord record) {
        if (record == null) {
            return;
        }
        records.add(record);
        LOGGER.info(
                "AI_ECONOMY operation={} epochMillis={} traceId={} spanId={} agent={} workItem={} model={} tokens={} estimatedCostUsd={} notes={}",
                record.getOperation(),
                record.getTimestampEpochMillis(),
                value(record.getTraceId()),
                value(record.getSpanId()),
                value(record.getAgentId()),
                value(record.getWorkItemReference()),
                value(record.getModelProfileId()),
                record.getTotalTokens(),
                record.getEstimatedCostUsd(),
                value(record.getNotes()));
    }

    public List<AiEconomyRecord> snapshot() {
        return List.copyOf(records);
    }

    public double totalEstimatedCostUsd() {
        return records.stream().mapToDouble(AiEconomyRecord::getEstimatedCostUsd).sum();
    }

    public double totalEstimatedCostUsdForWorkItem(String workItemReference) {
        return records.stream()
                .filter(record -> workItemReference != null && workItemReference.equals(record.getWorkItemReference()))
                .mapToDouble(AiEconomyRecord::getEstimatedCostUsd)
                .sum();
    }

    private String value(String value) {
        return value == null || value.isBlank() ? "n/a" : value;
    }
}
