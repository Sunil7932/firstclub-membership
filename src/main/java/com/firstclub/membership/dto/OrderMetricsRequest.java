package com.firstclub.membership.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderMetricsRequest(
        @NotNull @Min(0) Integer lifetimeOrderCount,
        @NotNull @DecimalMin("0.00") BigDecimal monthlyOrderValue,
        LocalDate metricsMonth
) {
}
