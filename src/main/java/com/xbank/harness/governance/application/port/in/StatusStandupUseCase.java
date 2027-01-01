package com.xbank.harness.governance.application.port.in;

import com.xbank.harness.governance.domain.StandupCommentRecord;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReply;

import java.util.List;

/**
 * Hexagonal inbound port for governed status standup reply submission and digest rendering (XBF-30).
 */
public interface StatusStandupUseCase {

    StandupEvaluationResult submitStandupReply(StandupReply reply);

    String renderStandupDigest();

    List<StandupCommentRecord> recordedComments();
}
