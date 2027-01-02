package com.xbank.harness.governance.application.port.in;

import com.xbank.harness.governance.domain.StandupCadenceScorecard;
import com.xbank.harness.governance.domain.StandupCarryoverDelta;
import com.xbank.harness.governance.domain.StandupCommentRecord;
import com.xbank.harness.governance.domain.StandupContinuityReport;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReadOnlyEvidenceAudit;
import com.xbank.harness.governance.domain.StandupReply;
import com.xbank.harness.governance.domain.StandupRosterAuditReport;
import com.xbank.harness.governance.domain.StandupSessionDescriptor;
import com.xbank.harness.governance.domain.StandupYearEndHandover;

import java.util.List;
import java.util.Map;

/**
 * Hexagonal inbound port for multi-session status standup governance and cross-day carryover
 * tracking (XBF-31).
 */
public interface StandupSessionRegistryUseCase {

    StandupEvaluationResult submitActiveStandupReply(StandupReply reply);

    StandupEvaluationResult submitStandupReply(String standupDate, StandupReply reply);

    StandupCarryoverDelta computeCarryoverDelta(String previousDate, String currentDate);

    StandupRosterAuditReport auditActiveStandupRoster(String previousDate, List<String> expectedActorRoles);

    StandupRosterAuditReport auditStandupRoster(String standupDate, String previousDate, List<String> expectedActorRoles);

    StandupContinuityReport buildContinuityReport(
            String fromDate,
            String toDate,
            int staleWipThresholdDays,
            List<String> expectedActorRoles
    );

    StandupCadenceScorecard buildCadenceScorecard(
            String fromDate,
            String toDate,
            List<String> expectedActorRoles
    );

    StandupReadOnlyEvidenceAudit auditReadOnlyEvidence(
            String standupDate,
            Map<String, String> verifiedPrUrlToSha,
            String verificationTimezone
    );

    StandupYearEndHandover buildYearEndHandover(
            String fromDate,
            String closingDate,
            int targetRolloverYear,
            List<String> expectedActorRoles
    );

    void assertStandupCardCannotBeClosed(String cardKey);

    String renderActiveStandupDigest();

    String renderSessionDigest(String standupDate);

    List<StandupCommentRecord> recordedComments(String standupDate);

    List<StandupSessionDescriptor> registeredSessions();
}
