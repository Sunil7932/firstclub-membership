package com.firstclub.membership.rule;

import com.firstclub.membership.entity.RuleType;
import com.firstclub.membership.entity.TierEligibilityRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TierEligibilityEvaluatorTest {

    private final OrderCountRuleEvaluator orderCount = new OrderCountRuleEvaluator();
    private final MonthlyOrderValueRuleEvaluator monthlyValue = new MonthlyOrderValueRuleEvaluator();
    private final CohortRuleEvaluator cohort = new CohortRuleEvaluator();

    @Test
    void orderCountRequiresThreshold() {
        TierEligibilityRule rule = new TierEligibilityRule();
        rule.setRuleType(RuleType.ORDER_COUNT);
        rule.setMinOrderCount(10);

        EligibilityContext below = context(9, "0", YearMonth.of(2026, 8), null);
        EligibilityContext at = context(10, "0", YearMonth.of(2026, 8), null);
        assertFalse(orderCount.isSatisfied(rule, below));
        assertTrue(orderCount.isSatisfied(rule, at));
    }

    @Test
    void monthlyValueIgnoresStaleMonth() {
        TierEligibilityRule rule = new TierEligibilityRule();
        rule.setRuleType(RuleType.MONTHLY_ORDER_VALUE);
        rule.setMinMonthlyOrderValue(new BigDecimal("5000.00"));

        EligibilityContext stale = new EligibilityContext(0, new BigDecimal("9000.00"),
                YearMonth.of(2026, 7), YearMonth.of(2026, 8), null);
        EligibilityContext current = new EligibilityContext(0, new BigDecimal("5000.00"),
                YearMonth.of(2026, 8), YearMonth.of(2026, 8), null);
        assertFalse(monthlyValue.isSatisfied(rule, stale));
        assertTrue(monthlyValue.isSatisfied(rule, current));
    }

    @Test
    void cohortMatchesIgnoringCase() {
        TierEligibilityRule rule = new TierEligibilityRule();
        rule.setRuleType(RuleType.COHORT);
        rule.setCohortCode("PREMIUM");

        assertTrue(cohort.isSatisfied(rule, context(0, "0", YearMonth.of(2026, 8), "premium")));
        assertFalse(cohort.isSatisfied(rule, context(0, "0", YearMonth.of(2026, 8), "STANDARD")));
    }

    private EligibilityContext context(int orders, String monthly, YearMonth month, String cohortCode) {
        return new EligibilityContext(orders, new BigDecimal(monthly), month, month, cohortCode);
    }
}
