package com.xbank.harness.governance.application.service;

import com.xbank.harness.governance.domain.OperatingRulesConfig;
import com.xbank.harness.governance.domain.OperatingRulesPolicy;
import com.xbank.harness.governance.domain.ReviewEvidence;
import com.xbank.harness.governance.domain.RuleEvaluationResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Hexagonal application service exposing {@link OperatingRulesPolicy} configured via Twelve-Factor properties.
 */
@Service
public class OperatingRulesService {

    private final OperatingRulesPolicy policy;

    @Autowired
    public OperatingRulesService(
            @Value("${governance.operating-rules.wip-limit:2}") int wipLimit,
            @Value("${governance.operating-rules.restrict-final-columns:true}") boolean restrictFinalColumns,
            @Value("${governance.operating-rules.protected-branches:main,master}") String protectedBranchesCsv
    ) {
        this(new OperatingRulesConfig(
                wipLimit,
                restrictFinalColumns,
                parseCsv(protectedBranchesCsv),
                OperatingRulesConfig.defaults().finalColumns(),
                OperatingRulesConfig.defaults().finalColumnApproverRoles()
        ));
    }

    public OperatingRulesService(OperatingRulesConfig config) {
        this.policy = new OperatingRulesPolicy(config);
    }

    public RuleEvaluationResult validateBranchAndPr(String cardKey, String branchName, String prTitle) {
        return policy.validateBranchAndPr(cardKey, branchName, prTitle);
    }

    public RuleEvaluationResult claimCard(String actorRole, String cardKey) {
        return policy.claimCard(actorRole, cardKey);
    }

    public RuleEvaluationResult moveToInReview(String actorRole, String cardKey, ReviewEvidence evidence) {
        return policy.moveToInReview(actorRole, cardKey, evidence);
    }

    public RuleEvaluationResult moveToDone(String actorRole, String cardKey) {
        return policy.moveToDone(actorRole, cardKey);
    }

    public RuleEvaluationResult validatePushTarget(String branchName) {
        return policy.validatePushTarget(branchName);
    }

    private static Set<String> parseCsv(String csv) {
        return Arrays.stream((csv == null ? "" : csv).split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
