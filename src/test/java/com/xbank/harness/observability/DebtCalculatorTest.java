package com.xbank.harness.observability;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DebtCalculatorTest {

    private final DebtCalculator calculator = new DebtCalculator();

    @Test
    void computesTechnicalDebtIndexAsSumOfComplexityTimesRiskWeight() {
        List<DebtCalculator.DebtItem> items = List.of(
                new DebtCalculator.DebtItem("LegacyTemporalOrchestrator", 18, 2.5, "ORCHESTRATION"),
                new DebtCalculator.DebtItem("VectorRuleAdapter", 10, 1.8, "DATA"),
                new DebtCalculator.DebtItem("OpenFinanceWorkflowImpl", 12, 2.0, "APPLICATION"));

        double index = calculator.calculateDebtIndex(items);
        DebtCalculator.DebtAssessment assessment = calculator.assess(items);

        // 18*2.5 + 10*1.8 + 12*2.0 = 45 + 18 + 24 = 87.0
        assertEquals(87.0, index, 0.001);
        assertEquals(DebtCalculator.DebtTier.HIGH, assessment.tier());
        assertEquals(3, assessment.itemCount());
        assertEquals("LegacyTemporalOrchestrator", assessment.highestRiskComponent());
    }

    @Test
    void returnsZeroAndLowTierForEmptyInput() {
        assertEquals(0.0, calculator.calculateDebtIndex(List.of()));
        DebtCalculator.DebtAssessment assessment = calculator.assess(List.of());
        assertEquals(DebtCalculator.DebtTier.LOW, assessment.tier());
        assertEquals("NONE", assessment.highestRiskComponent());
    }

    @Test
    void classifiesAllDebtSeverityTiersAccurately() {
        assertEquals(DebtCalculator.DebtTier.LOW, calculator.classifyTier(24.99));
        assertEquals(DebtCalculator.DebtTier.MODERATE, calculator.classifyTier(25.0));
        assertEquals(DebtCalculator.DebtTier.HIGH, calculator.classifyTier(75.0));
        assertEquals(DebtCalculator.DebtTier.CRITICAL, calculator.classifyTier(150.0));
    }

    @Test
    void rejectsNegativeComplexityOrInvalidRiskWeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new DebtCalculator.DebtItem("BadComp", -1, 1.0, "CODE"));
        assertThrows(IllegalArgumentException.class,
                () -> new DebtCalculator.DebtItem("BadComp", 5, -0.5, "CODE"));
        assertThrows(IllegalArgumentException.class,
                () -> new DebtCalculator.DebtItem("BadComp", 5, Double.NaN, "CODE"));
    }
}
