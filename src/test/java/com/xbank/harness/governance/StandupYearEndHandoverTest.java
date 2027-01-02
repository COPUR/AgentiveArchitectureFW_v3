package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.StandupSessionRegistryUseCase;
import com.xbank.harness.governance.application.service.StandupSessionRegistryService;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReply;
import com.xbank.harness.governance.domain.StandupSessionDescriptor;
import com.xbank.harness.governance.domain.StandupSessionRegistry;
import com.xbank.harness.governance.domain.StandupYearEndHandover;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry.TelemetryEntry;
import com.xbank.harness.security.PiiMaskerFilter;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-38:
 * [STATUS-STANDUP 2026-12-31] year-end Agentive Enterprise Architecture status standup,
 * 2027 rollover handover, non-closable standing card guard, OPS-RULES enforcement,
 * idempotency, and anonymized DORA/token telemetry (clears DEBT-XBF-4AF6F10F,
 * DEBT-XBF-D343F3B7, DEBT-XBF-3F89A76B).
 */
class StandupYearEndHandoverTest {

    @Test
    void xbf38AndXbf17GherkinSpecsExistWithoutBoilerplate() throws Exception {
        Path xbf38 = Path.of("features/backlog/xbf_38.feature");
        assertTrue(Files.isRegularFile(xbf38), "Missing Gherkin spec: features/backlog/xbf_38.feature");
        String text38 = Files.readString(xbf38, StandardCharsets.UTF_8);
        assertFalse(text38.contains("is implemented as described"));
        assertFalse(text38.contains("handles that input"));
        assertTrue(text38.contains("@XBF-38"));
        assertTrue(text38.contains("@UC-XBF-BACKLOG"));
        assertTrue(text38.contains("@XBF-FS-BACKLOG"));
        assertTrue(text38.contains("@XBF-F-38"));
        assertTrue(text38.contains("2026-12-31"));
        assertTrue(text38.contains("XBF-38"));
        assertTrue(text38.contains("bulunamadı"));
        assertTrue(text38.contains("IDEMPOTENT_NOOP"));

        // Confirm DEBT-XBF-3F89A76B standalone feature file is also present and non-boilerplate.
        Path xbf17 = Path.of("features/backlog/xbf_17.feature");
        assertTrue(Files.isRegularFile(xbf17), "Missing Gherkin spec: features/backlog/xbf_17.feature");
        String text17 = Files.readString(xbf17, StandardCharsets.UTF_8);
        assertFalse(text17.contains("is implemented as described"));
        assertFalse(text17.contains("handles that input"));
        assertTrue(text17.contains("@XBF-17"));
    }

    @Test
    void yearEndHandoverRoutes20261231RepliesCarriesOverWipBlockersSilentActorsAndDoraTelemetry() {
        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-03", "XBF-7"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-10", "XBF-30"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-11", "XBF-31"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-15", "XBF-32"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-25", "XBF-33"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-30", "XBF-36"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-31", "XBF-38"));

        // 2026-12-30 blocker baseline
        assertTrue(registry.submitReply("2026-12-30", new StandupReply(
                "squad-security", "XBF-18", "bulunamadı", null, null,
                "Escalate KMS policy review", "Awaiting KMS sign-off", false, false
        )).allowed());

        // 2026-12-31 year-end replies (XBF-38)
        StandupEvaluationResult chief = registry.submitReply("2026-12-31", new StandupReply(
                "chief-xbf", "XBF-28", "PR #44",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/44", "3f98f3e",
                "Roll XBF-28 into 2027 sprint", "yok", false, false
        ));
        assertTrue(chief.allowed());
        assertEquals("XBF-28", chief.targetCardKey());

        StandupEvaluationResult sec = registry.submitReply("2026-12-31", new StandupReply(
                "squad-security", "XBF-18", "bulunamadı", null, null,
                "Carry XBF-18 blocker into 2027", "Awaiting KMS sign-off", false, false
        ));
        assertTrue(sec.allowed());
        assertEquals("XBF-18", sec.targetCardKey());

        StandupEvaluationResult idle = registry.submitReply("2026-12-31", new StandupReply(
                "squad-data", "yok", "yok", null, null,
                "Start 2027 queue intake", "bulunamadı", false, false
        ));
        assertTrue(idle.allowed());
        assertEquals("XBF-38", idle.targetCardKey());

        // XBF-38 is a standing standup card and must never be closable.
        assertFalse(registry.isStandupCardClosable("XBF-38"));
        assertThrows(IllegalStateException.class, () -> registry.assertStandupCardCannotBeClosed("XBF-38"));

        StandupYearEndHandover handover = registry.buildYearEndHandover(
                "2026-12-03",
                "2026-12-31",
                2027,
                List.of("chief-xbf", "squad-security", "squad-data", "squad-runtime"),
                3,
                14500L,
                0.0425
        );

        assertEquals("2026-12-03", handover.fromDate());
        assertEquals("2026-12-31", handover.closingDate());
        assertEquals("XBF-38", handover.closingCardKey());
        assertEquals(2027, handover.targetRolloverYear());
        assertEquals(7, handover.sessionCount());
        assertEquals(List.of("XBF-7", "XBF-30", "XBF-31", "XBF-32", "XBF-33", "XBF-36", "XBF-38"), handover.sessionCardKeys());
        assertEquals(List.of("XBF-18", "XBF-28"), handover.carriedOverWipCards());
        assertEquals(Map.of("XBF-18", "Awaiting KMS sign-off"), handover.unresolvedBlockersByCard());
        assertEquals(List.of("squad-runtime"), handover.silentExpectedActors());
        assertEquals("bulunamadı", handover.missingEvidenceMarker());
        assertEquals(0, handover.doneTransitionsAttempted());
        assertFalse(handover.decisionFabricationAllowed());
        assertFalse(handover.closingCardClosable());
        assertEquals(3, handover.doraDeploymentCount());
        assertEquals(14500L, handover.doraTotalTokens());
        assertEquals(0.0425, handover.doraTotalCostUsd());

        String md = handover.renderMarkdownHandover();
        assertTrue(md.contains("2026-12-31"));
        assertTrue(md.contains("XBF-38"));
        assertTrue(md.contains("2027"));
        assertTrue(md.contains("XBF-18"));
        assertTrue(md.contains("XBF-28"));
        assertTrue(md.contains("squad-runtime"));
        assertTrue(md.contains("bulunamadı"));
        assertTrue(md.contains("14500"));
        assertTrue(md.contains("Done transitions: 0"));

        // Narrow clean handover with zero blockers and zero silent actors
        StandupYearEndHandover clean = registry.buildYearEndHandover(
                "2026-12-31",
                "2026-12-31",
                2027,
                List.of("chief-xbf", "squad-security", "squad-data"),
                0,
                0L,
                0.0
        );
        assertTrue(clean.silentExpectedActors().isEmpty());
        assertTrue(clean.renderMarkdownHandover().contains("None"));
    }

    @Test
    void yearEndHandoverAndRegistryFailClosedOnInvalidInputsAndOpsRuleViolations() {
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                " ", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-31", "2026-12-10", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2026, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", " ", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 2, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "wrong", 0, false, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 1, false, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, true, false, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, true, 0, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, -1, 0L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, 0, -5L, 0.0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupYearEndHandover(
                "2026-12-03", "2026-12-31", "XBF-38", 2027, 1, List.of("XBF-38"),
                List.of(), Map.of(), List.of(), "bulunamadı", 0, false, false, 0, 0L, -0.1
        ));

        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-30", "XBF-36"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-31", "XBF-38"));

        assertThrows(IllegalArgumentException.class, () ->
                registry.buildYearEndHandover("2026-12-31", "2026-12-30", 2027, List.of("chief-xbf"), 0, 0L, 0.0));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildYearEndHandover("2026-12-30", "2026-12-31", 2026, List.of("chief-xbf"), 0, 0L, 0.0));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildYearEndHandover("2026-12-30", "2026-12-31", 2027, List.of(), 0, 0L, 0.0));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildYearEndHandover("2026-12-30", "2026-12-31", 2027, List.of(" "), 0, 0L, 0.0));

        assertEquals("DONE_TRANSITION_FORBIDDEN_IN_STANDUP", registry.submitReply("2026-12-31", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Close card", "yok", true, false
        )).code());
        assertEquals("DECISION_FABRICATION_FORBIDDEN", registry.submitReply("2026-12-31", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Invent decision", "yok", false, true
        )).code());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", registry.submitReply("2026-12-31", new StandupReply(
                "chief-xbf", "XBF-28", "Done without link", null, null, "Next", "yok", false, false
        )).code());
        assertEquals("PII_LEAK_FORBIDDEN", registry.submitReply("2026-12-31", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Check /home/dev/secret", "yok", false, false
        )).code());
        assertTrue(registry.recordedComments("2026-12-31").isEmpty());
    }

    @Test
    void serviceSupports20261231HandoverIdempotencyAnonymizedDoraTelemetryAndTwelveFactorConfig() throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        telemetry.record(new TelemetryEntry(
                "XBF-28", "chief-xbf", true, 120L, false, 0L,
                1200L, 600L, 200L, 0.015,
                "Shipped PR #44 from /home/dev/workspace"
        ));

        StandupSessionRegistryUseCase service = new StandupSessionRegistryService(
                "2026-12-31",
                "XBF-38",
                "po-assistant",
                "2026-12-03:XBF-7,2026-12-10:XBF-30,2026-12-11:XBF-31,2026-12-15:XBF-32,2026-12-25:XBF-33,2026-12-30:XBF-36,2026-12-31:XBF-38",
                telemetry
        );

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-28",
                "PR #44",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/44",
                "3f98f3e",
                "Carry XBF-28 into 2027",
                "yok",
                false,
                false
        );

        StandupEvaluationResult first = service.submitActiveStandupReply(reply);
        StandupEvaluationResult second = service.submitActiveStandupReply(reply);
        assertTrue(first.allowed());
        assertFalse(first.idempotent());
        assertTrue(second.allowed());
        assertTrue(second.idempotent());
        assertEquals("IDEMPOTENT_NOOP", second.code());
        assertEquals(1, service.recordedComments("2026-12-31").size());

        StandupYearEndHandover h1 = service.buildYearEndHandover(
                "2026-12-03", "2026-12-31", 2027, List.of("chief-xbf", "squad-ops")
        );
        StandupYearEndHandover h2 = service.buildYearEndHandover(
                "2026-12-03", "2026-12-31", 2027, List.of("chief-xbf", "squad-ops")
        );
        assertEquals(h1.renderMarkdownHandover(), h2.renderMarkdownHandover());
        assertEquals(7, h1.sessionCount());
        assertEquals(List.of("XBF-28"), h1.carriedOverWipCards());
        assertEquals(List.of("squad-ops"), h1.silentExpectedActors());
        assertEquals(1, h1.doraDeploymentCount());
        assertEquals(2000L, h1.doraTotalTokens());
        assertEquals(0.015, h1.doraTotalCostUsd());
        assertEquals(0, h1.doneTransitionsAttempted());
        assertThrows(IllegalStateException.class, () -> service.assertStandupCardCannotBeClosed("XBF-38"));

        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"));
            assertFalse(note.contains("/home/"));
        }

        String appYml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("2026-12-31:XBF-38"));
        assertTrue(appYml.contains("XBF_STANDUP_CLOSEOUT_DATE:2026-12-31"));
        assertTrue(appYml.contains("XBF_STANDUP_CLOSEOUT_CARD_KEY:XBF-38"));
    }
}
