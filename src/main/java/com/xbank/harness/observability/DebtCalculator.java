package com.xbank.harness.observability;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Calculates the Technical Debt Index as {@code sum(complexity * riskWeight)}
 * across architectural components and classifies the aggregate risk tier.
 */
@Component
public class DebtCalculator {

    public enum DebtTier {
        LOW,
        MODERATE,
        HIGH,
        CRITICAL
    }

    public record DebtItem(
            String componentName,
            int complexity,
            double riskWeight,
            String category
    ) {
        public DebtItem {
            if (componentName == null || componentName.isBlank()) {
                throw new IllegalArgumentException("componentName must not be blank.");
            }
            if (complexity < 0) {
                throw new IllegalArgumentException("complexity must be non-negative.");
            }
            if (Double.isNaN(riskWeight) || Double.isInfinite(riskWeight) || riskWeight < 0.0) {
                throw new IllegalArgumentException("riskWeight must be a non-negative finite number.");
            }
            category = (category == null || category.isBlank()) ? "GENERAL" : category.trim();
        }

        public double weightedScore() {
            return complexity * riskWeight;
        }
    }

    public record DebtAssessment(
            double debtIndex,
            DebtTier tier,
            int itemCount,
            String highestRiskComponent
    ) {
    }

    public double calculateDebtIndex(List<DebtItem> items) {
        if (items == null || items.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (DebtItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("DebtItem list must not contain null elements.");
            }
            total += item.weightedScore();
        }
        return Math.round(total * 100.0) / 100.0;
    }

    public DebtAssessment assess(List<DebtItem> items) {
        if (items == null || items.isEmpty()) {
            return new DebtAssessment(0.0, DebtTier.LOW, 0, "NONE");
        }
        double debtIndex = calculateDebtIndex(items);
        DebtItem topItem = items.stream()
                .max((a, b) -> Double.compare(a.weightedScore(), b.weightedScore()))
                .orElseThrow();
        return new DebtAssessment(debtIndex, classifyTier(debtIndex), items.size(), topItem.componentName());
    }

    public DebtTier classifyTier(double debtIndex) {
        if (debtIndex >= 150.0) {
            return DebtTier.CRITICAL;
        }
        if (debtIndex >= 75.0) {
            return DebtTier.HIGH;
        }
        if (debtIndex >= 25.0) {
            return DebtTier.MODERATE;
        }
        return DebtTier.LOW;
    }
}
