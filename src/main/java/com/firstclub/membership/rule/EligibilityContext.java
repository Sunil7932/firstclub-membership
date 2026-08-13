package com.firstclub.membership.rule;

import java.math.BigDecimal;
import java.time.YearMonth;

public record EligibilityContext(
        int lifetimeOrderCount,
        BigDecimal monthlyOrderValue,
        YearMonth metricsMonth,
        YearMonth currentMonth,
        String cohortCode
) {
    public BigDecimal effectiveMonthlyOrderValue() {
        if (metricsMonth == null || !metricsMonth.equals(currentMonth)) {
            return BigDecimal.ZERO;
        }
        return monthlyOrderValue != null ? monthlyOrderValue : BigDecimal.ZERO;
    }
}
