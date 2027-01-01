package com.xbank.harness.governance.application.service;

import com.xbank.harness.governance.application.port.in.StatusStandupUseCase;
import com.xbank.harness.governance.domain.StandupCommentRecord;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReply;
import com.xbank.harness.governance.domain.StatusStandupPolicy;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry.TelemetryEntry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Hexagonal application service exposing {@link StatusStandupPolicy} configured via Twelve-Factor
 * properties and emitting anonymized DORA/token telemetry with zero PII leakage (XBF-30).
 */
@Service
public class StatusStandupService implements StatusStandupUseCase {

    private final StatusStandupPolicy policy;
    private final String standupCardKey;
    private final AnonymizedDoraTokenTelemetry telemetry;

    public StatusStandupService(
            @Value("${governance.standup.date:2026-12-10}") String standupDate,
            @Value("${governance.standup.card-key:XBF-30}") String standupCardKey,
            @Value("${governance.standup.facilitator-role:po-assistant}") String facilitatorRole,
            @Value("${governance.standup.allow-done-transition:false}") boolean allowDoneTransition,
            AnonymizedDoraTokenTelemetry telemetry
    ) {
        this.policy = new StatusStandupPolicy(standupDate, standupCardKey, facilitatorRole, allowDoneTransition);
        this.standupCardKey = standupCardKey;
        this.telemetry = telemetry;
    }

    @Override
    public StandupEvaluationResult submitStandupReply(StandupReply reply) {
        StandupEvaluationResult result = policy.submitReply(reply);
        if (telemetry != null) {
            String actor = ("PII_LEAK_FORBIDDEN".equals(result.code())
                    || reply == null || reply.actorRole() == null || reply.actorRole().isBlank())
                    ? "redacted-role"
                    : reply.actorRole().trim();
            String card = result.targetCardKey() != null ? result.targetCardKey() : standupCardKey;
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
                    "Standup reply evaluated: code=" + result.code() + ", target=" + card
            ));
        }
        return result;
    }

    @Override
    public String renderStandupDigest() {
        return policy.renderStandupSummaryMarkdown();
    }

    @Override
    public List<StandupCommentRecord> recordedComments() {
        return policy.recordedComments();
    }
}
