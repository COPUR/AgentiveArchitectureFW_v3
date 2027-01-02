package com.xbank.harness.governance.application.service;

import com.xbank.harness.governance.application.port.in.StandupSessionRegistryUseCase;
import com.xbank.harness.governance.domain.StandupCadenceScorecard;
import com.xbank.harness.governance.domain.StandupCarryoverDelta;
import com.xbank.harness.governance.domain.StandupCommentRecord;
import com.xbank.harness.governance.domain.StandupContinuityReport;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReadOnlyEvidenceAudit;
import com.xbank.harness.governance.domain.StandupReply;
import com.xbank.harness.governance.domain.StandupRosterAuditReport;
import com.xbank.harness.governance.domain.StandupSessionDescriptor;
import com.xbank.harness.governance.domain.StandupSessionRegistry;
import com.xbank.harness.governance.domain.StandupYearEndHandover;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry.TelemetryEntry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry.TelemetrySummary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Hexagonal application service exposing {@link StandupSessionRegistry} configured via
 * Twelve-Factor properties and emitting anonymized DORA/token telemetry with zero PII
 * leakage (XBF-31).
 */
@Service
public class StandupSessionRegistryService implements StandupSessionRegistryUseCase {

    private final StandupSessionRegistry registry;
    private final String activeDate;
    private final AnonymizedDoraTokenTelemetry telemetry;

    public StandupSessionRegistryService(
            @Value("${governance.standup.active-date:2026-12-15}") String activeDate,
            @Value("${governance.standup.active-card-key:XBF-32}") String activeCardKey,
            @Value("${governance.standup.facilitator-role:po-assistant}") String facilitatorRole,
            @Value("${governance.standup.sessions:2026-12-03:XBF-7,2026-12-10:XBF-30,2026-12-11:XBF-31,2026-12-15:XBF-32,2026-12-25:XBF-33,2026-12-30:XBF-36,2026-12-31:XBF-38}") String sessionsCsv,
            AnonymizedDoraTokenTelemetry telemetry
    ) {
        this.registry = new StandupSessionRegistry(facilitatorRole);
        StandupSessionDescriptor activeDescriptor = new StandupSessionDescriptor(activeDate, activeCardKey);
        this.activeDate = activeDescriptor.standupDate();
        this.telemetry = telemetry;

        if (sessionsCsv != null && !sessionsCsv.isBlank()) {
            for (String token : sessionsCsv.split(",")) {
                String trimmed = token.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                String[] parts = trimmed.split(":", -1);
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Invalid standup session spec (expected YYYY-MM-DD:CARD-KEY): " + trimmed);
                }
                registry.registerSession(new StandupSessionDescriptor(parts[0], parts[1]));
            }
        }

        if (!registry.hasSession(this.activeDate)) {
            registry.registerSession(activeDescriptor);
        }
    }

    @Override
    public StandupEvaluationResult submitActiveStandupReply(StandupReply reply) {
        return submitStandupReply(activeDate, reply);
    }

    @Override
    public StandupEvaluationResult submitStandupReply(String standupDate, StandupReply reply) {
        StandupEvaluationResult result = registry.submitReply(standupDate, reply);
        if (telemetry != null) {
            String actor = ("PII_LEAK_FORBIDDEN".equals(result.code())
                    || reply == null || reply.actorRole() == null || reply.actorRole().isBlank())
                    ? "redacted-role"
                    : reply.actorRole().trim();
            String card = result.targetCardKey() != null
                    ? result.targetCardKey()
                    : registry.cardKeyForDate(standupDate);
            telemetry.record(new TelemetryEntry(
                    card,
                    actor,
                    false,
                    0L,
                    false,
                    0L,
                    0L,
                    0L,
                    0L,
                    0.0,
                    "Standup session reply evaluated: date=" + standupDate
                            + ", code=" + result.code() + ", target=" + card
            ));
        }
        return result;
    }

    @Override
    public StandupCarryoverDelta computeCarryoverDelta(String previousDate, String currentDate) {
        return registry.computeCarryoverDelta(previousDate, currentDate);
    }

    @Override
    public StandupRosterAuditReport auditActiveStandupRoster(String previousDate, List<String> expectedActorRoles) {
        return auditStandupRoster(activeDate, previousDate, expectedActorRoles);
    }

    @Override
    public StandupRosterAuditReport auditStandupRoster(
            String standupDate,
            String previousDate,
            List<String> expectedActorRoles
    ) {
        StandupRosterAuditReport report = registry.auditSessionRoster(standupDate, previousDate, expectedActorRoles);
        if (telemetry != null) {
            telemetry.record(new TelemetryEntry(
                    report.standupCardKey(),
                    "po-assistant",
                    false,
                    0L,
                    false,
                    0L,
                    0L,
                    0L,
                    0L,
                    0.0,
                    "Standup roster audited: date=" + report.standupDate()
                            + ", reported=" + report.reportedActors().size()
                            + ", missing=" + report.missingActors().size()
                            + ", blockers=" + report.activeBlockersByCard().size()
            ));
        }
        return report;
    }

    @Override
    public StandupContinuityReport buildContinuityReport(
            String fromDate,
            String toDate,
            int staleWipThresholdDays,
            List<String> expectedActorRoles
    ) {
        StandupContinuityReport report = registry.buildContinuityReport(
                fromDate, toDate, staleWipThresholdDays, expectedActorRoles
        );
        if (telemetry != null) {
            telemetry.record(new TelemetryEntry(
                    registry.cardKeyForDate(toDate),
                    "po-assistant",
                    false,
                    0L,
                    false,
                    0L,
                    0L,
                    0L,
                    0L,
                    0.0,
                    "Standup continuity audited: window=" + report.fromDate() + ".." + report.toDate()
                            + ", stale_wip=" + report.staleWipCards().size()
                            + ", blockers=" + report.persistentBlockers().size()
                            + ", silent=" + report.unverifiedOrSilentActors().size()
            ));
        }
        return report;
    }

    @Override
    public StandupCadenceScorecard buildCadenceScorecard(
            String fromDate,
            String toDate,
            List<String> expectedActorRoles
    ) {
        StandupCadenceScorecard scorecard = registry.buildCadenceScorecard(
                fromDate, toDate, expectedActorRoles
        );
        if (telemetry != null) {
            telemetry.record(new TelemetryEntry(
                    registry.cardKeyForDate(toDate),
                    "po-assistant",
                    false,
                    0L,
                    false,
                    0L,
                    0L,
                    0L,
                    0L,
                    0.0,
                    "Standup cadence scorecard generated: window=" + scorecard.fromDate() + ".." + scorecard.toDate()
                            + ", sessions=" + scorecard.sessionCount()
                            + ", replies=" + scorecard.totalRepliesRecorded()
                            + ", chronic_blockers=" + scorecard.chronicBlockersByCard().size()
                            + ", unresponsive=" + scorecard.unresponsiveExpectedActors().size()
            ));
        }
        return scorecard;
    }

    @Override
    public StandupReadOnlyEvidenceAudit auditReadOnlyEvidence(
            String standupDate,
            Map<String, String> verifiedPrUrlToSha,
            String verificationTimezone
    ) {
        StandupReadOnlyEvidenceAudit audit = registry.auditReadOnlyEvidence(
                standupDate, verifiedPrUrlToSha, verificationTimezone
        );
        if (telemetry != null) {
            telemetry.record(new TelemetryEntry(
                    audit.standupCardKey(),
                    "po-assistant",
                    false,
                    0L,
                    false,
                    0L,
                    0L,
                    0L,
                    0L,
                    0.0,
                    "Standup read-only gh evidence audited: date=" + audit.standupDate()
                            + ", tz=" + audit.verificationTimezone()
                            + ", verified=" + audit.verifiedEvidenceByActor().size()
                            + ", unverified=" + audit.unverifiedClaimsByActor().size()
                            + ", no_work=" + audit.noWorkReportedActors().size()
            ));
        }
        return audit;
    }

    @Override
    public StandupYearEndHandover buildYearEndHandover(
            String fromDate,
            String closingDate,
            int targetRolloverYear,
            List<String> expectedActorRoles
    ) {
        TelemetrySummary summary = telemetry == null
                ? new TelemetrySummary(0, 0.0, 0.0, 0.0, 0L, 0.0)
                : telemetry.summarize();
        StandupYearEndHandover handover = registry.buildYearEndHandover(
                fromDate,
                closingDate,
                targetRolloverYear,
                expectedActorRoles,
                summary.deploymentCount(),
                summary.totalTokens(),
                summary.totalCostUsd()
        );
        if (telemetry != null) {
            telemetry.record(new TelemetryEntry(
                    handover.closingCardKey(),
                    "po-assistant",
                    false,
                    0L,
                    false,
                    0L,
                    0L,
                    0L,
                    0L,
                    0.0,
                    "Standup year-end rollover handover generated: window="
                            + handover.fromDate() + ".." + handover.closingDate()
                            + ", targetYear=" + handover.targetRolloverYear()
                            + ", carriedWip=" + handover.carriedOverWipCards().size()
                            + ", blockers=" + handover.unresolvedBlockersByCard().size()
                            + ", silent=" + handover.silentExpectedActors().size()
            ));
        }
        return handover;
    }

    @Override
    public void assertStandupCardCannotBeClosed(String cardKey) {
        registry.assertStandupCardCannotBeClosed(cardKey);
    }

    @Override
    public String renderActiveStandupDigest() {
        return registry.renderSessionDigest(activeDate);
    }

    @Override
    public String renderSessionDigest(String standupDate) {
        return registry.renderSessionDigest(standupDate);
    }

    @Override
    public List<StandupCommentRecord> recordedComments(String standupDate) {
        return registry.recordedComments(standupDate);
    }

    @Override
    public List<StandupSessionDescriptor> registeredSessions() {
        return registry.registeredSessions();
    }
}
