package com.firstclub.membership.dto;

import java.math.BigDecimal;

public record PlanResponse(
        String code,
        String name,
        int durationMonths,
        BigDecimal price,
        String currency
) {
}
