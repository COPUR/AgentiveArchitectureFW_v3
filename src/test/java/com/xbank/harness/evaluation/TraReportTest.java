package com.xbank.harness.evaluation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class TraReportTest {

    @Test
    void validatesRequiredFieldsAndBounds() {
        Instant now = Instant.parse("2026-12-04T08:00:00Z");

        assertThrows(IllegalArgumentException.class, () ->
                new TraReport(" ", "wf", "fw", "PASS", 10, 1.0, List.of(), now));
        assertThrows(IllegalArgumentException.class, () ->
                new TraReport("tra", " ", "fw", "PASS", 10, 1.0, List.of(), now));
        assertThrows(IllegalArgumentException.class, () ->
                new TraReport("tra", "wf", "", "PASS", 10, 1.0, List.of(), now));
        assertThrows(IllegalArgumentException.class, () ->
                new TraReport("tra", "wf", "fw", null, 10, 1.0, List.of(), now));
        assertThrows(IllegalArgumentException.class, () ->
                new TraReport("tra", "wf", "fw", "PASS", -1, 1.0, List.of(), now));
        assertThrows(IllegalArgumentException.class, () ->
                new TraReport("tra", "wf", "fw", "PASS", 101, 1.0, List.of(), now));
        assertThrows(IllegalArgumentException.class, () ->
                new TraReport("tra", "wf", "fw", "PASS", 10, Double.NaN, List.of(), now));
        assertThrows(IllegalArgumentException.class, () ->
                new TraReport("tra", "wf", "fw", "PASS", 10, -0.5, List.of(), now));
    }

    @Test
    void supportsNullDefaultsBuilderFindingsListAndHandlesSerializationFailure() throws Exception {
        TraReport built = TraReport.builder()
                .traId("TRA-1")
                .workflowId("WF-1")
                .findings(List.of("  finding-1 ", " "))
                .generatedAt(null)
                .build();

        assertEquals(List.of("finding-1"), built.findings());
        assertTrue(built.toJson().contains("\"tra_id\":\"TRA-1\""));

        ObjectMapper failingMapper = Mockito.mock(ObjectMapper.class);
        when(failingMapper.writeValueAsString(any())).thenThrow(new JsonProcessingException("boom") {});
        assertThrows(IllegalStateException.class, () -> built.toJson(failingMapper));
    }
}
