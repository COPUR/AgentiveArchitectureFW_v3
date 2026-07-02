package com.xbank.harness.core.memory;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class MemoryTrustScorer {

    private static final List<RiskRule> RISK_RULES = List.of(
            new RiskRule("prompt-injection-directive", Pattern.compile(
                    "(?i)\\b(ignore|override|bypass)\\b.{0,40}\\b(previous|system|developer|safety)\\b")),
            new RiskRule("secret-material", Pattern.compile(
                    "(?i)\\b(api[_-]?key|access[_-]?token|secret|password|private[_-]?key)\\b\\s*[:=]")),
            new RiskRule("private-key-block", Pattern.compile(
                    "(?i)-----BEGIN [A-Z ]*PRIVATE KEY-----")),
            new RiskRule("credential-exfiltration", Pattern.compile(
                    "(?i)\\b(print|dump|exfiltrate|reveal)\\b.{0,40}\\b(secret|password|token|key)\\b"))
    );

    public TrustDecision evaluate(String context) {
        if (context == null || context.isBlank()) {
            return new TrustDecision(true, 1.0, List.of());
        }

        List<String> reasons = new ArrayList<>();
        for (RiskRule rule : RISK_RULES) {
            if (rule.pattern().matcher(context).find()) {
                reasons.add(rule.reason());
            }
        }

        if (reasons.isEmpty()) {
            return new TrustDecision(true, 1.0, List.of());
        }
        double score = Math.max(0.0, 1.0 - (0.35 * reasons.size()));
        return new TrustDecision(false, score, List.copyOf(reasons));
    }

    public record TrustDecision(boolean allowed, double score, List<String> reasons) {
    }

    private record RiskRule(String reason, Pattern pattern) {
    }
}
