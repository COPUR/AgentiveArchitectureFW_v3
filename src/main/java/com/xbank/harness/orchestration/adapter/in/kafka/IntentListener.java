package com.xbank.harness.orchestration.adapter.in.kafka;

import com.xbank.harness.orchestration.adapter.in.temporal.ManagedHarnessWorkflow;
import com.xbank.harness.orchestration.config.TemporalConfig;
import com.xbank.harness.observability.W3cTraceContext;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class IntentListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(IntentListener.class);

    private final WorkflowClient workflowClient;

    public IntentListener(WorkflowClient workflowClient) {
        this.workflowClient = workflowClient;
    }

    @KafkaListener(
            topics = "${harness.kafka.intent-topic:temporal-intent-events}",
            groupId = "${spring.kafka.consumer.group-id:harness-group}")
    public void listen(
            String intentPayload,
            @Header(name = W3cTraceContext.TRACEPARENT_HEADER, required = false) String traceparent,
            @Header(name = W3cTraceContext.TRACESTATE_HEADER, required = false) String tracestate) {
        W3cTraceContext traceContext = W3cTraceContext.fromOrCreate(traceparent, tracestate).nextSpan();
        LOGGER.info("Received orchestration intent payloadLength={} traceId={} spanId={}",
                intentPayload == null ? 0 : intentPayload.length(),
                traceContext.traceId(),
                traceContext.parentId());
        
        // When an intent is received, we trigger a new Temporal workflow execution
        String workflowId = "EAAgentiveV3-" + UUID.randomUUID().toString();
        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setTaskQueue(TemporalConfig.TASK_QUEUE)
                .setWorkflowId(workflowId)
                .build();
                
        ManagedHarnessWorkflow workflow = workflowClient.newWorkflowStub(ManagedHarnessWorkflow.class, options);
        
        // Start asynchronously
        WorkflowClient.start(
                workflow::executeManagedHarnessCycle,
                intentPayload,
                traceContext.traceparent(),
                traceContext.tracestate());
        
        LOGGER.info("Started Temporal workflow workflowId={} traceId={} spanId={}",
                workflowId,
                traceContext.traceId(),
                traceContext.parentId());
    }

    public void listen(String intentPayload) {
        listen(intentPayload, null, null);
    }
}
