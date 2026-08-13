package com.firstclub.membership.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderMetricsResponse(
        Long userId,
        int lifetimeOrderCount,
        BigDecimal monthlyOrderValue,
        LocalDate metricsMonth
) {
}
