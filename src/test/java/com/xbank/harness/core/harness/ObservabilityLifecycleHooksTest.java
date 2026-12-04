package com.xbank.harness.core.harness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xbank.harness.observability.TokenTracker;
import com.xbank.harness.observability.TraceLogger;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ObservabilityLifecycleHooksTest {

    @Test
    void logsTraceAndTracksTokensForShortAndLongToolOutputs() {
        TraceLogger traceLogger = new TraceLogger();
        TokenTracker tokenTracker = new TokenTracker();
        ObservabilityLifecycleHooks hooks = new ObservabilityLifecycleHooks(traceLogger, tokenTracker);

        ToolDefinition tool = new ToolDefinition() {
            @Override
            public String getName() {
                return "cmdb_tool";
            }

            @Override
            public String getDescription() {
                return "CMDB lookup";
            }

            @Override
            public String getInputSchema() {
                return "{}";
            }

            @Override
            public String execute(JsonNode input) {
                return "ok";
            }
        };

        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
            hooks.beforeToolCall(tool, new ObjectMapper().createObjectNode().put("domain", "Payments"));
            hooks.afterToolCall(tool, "short");
            hooks.afterToolCall(tool, "a".repeat(80));
        } finally {
            System.setOut(originalOut);
        }

        String output = captured.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Model requested tool: cmdb_tool"));
        assertTrue(output.contains("ToolCall_Generation]: +150 tokens. Total session usage: 150"));
        assertTrue(output.contains("Result snippet: short"));
        assertTrue(output.contains("..."));
        assertTrue(output.contains("ToolCall_Result]: +20 tokens. Total session usage: 171"));
    }
}
