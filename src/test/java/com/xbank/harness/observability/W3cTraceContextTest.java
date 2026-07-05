package com.xbank.harness.observability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class W3cTraceContextTest {

    @Test
    void createsValidTraceparentAndChildSpan() {
        W3cTraceContext root = W3cTraceContext.createRoot();
        W3cTraceContext child = root.nextSpan();

        assertTrue(root.traceparent().matches("^00-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}$"));
        assertEquals(root.traceId(), child.traceId());
        assertNotEquals(root.parentId(), child.parentId());
    }

    @Test
    void preservesIncomingValidTraceparent() {
        W3cTraceContext context = W3cTraceContext.fromOrCreate(
                "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01",
                "bank=ea-agentive-platform");

        assertEquals("0af7651916cd43dd8448eb211c80319c", context.traceId());
        assertEquals("b7ad6b7169203331", context.parentId());
        assertEquals("bank=ea-agentive-platform", context.tracestate());
    }

    @Test
    void replacesInvalidTraceparentWithNewRoot() {
        W3cTraceContext context = W3cTraceContext.fromOrCreate(
                "00-00000000000000000000000000000000-0000000000000000-01",
                "");

        assertNotEquals("00000000000000000000000000000000", context.traceId());
        assertNotEquals("0000000000000000", context.parentId());
    }
}
