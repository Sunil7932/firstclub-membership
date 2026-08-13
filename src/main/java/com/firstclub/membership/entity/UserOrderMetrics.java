package com.firstclub.membership.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "user_order_metrics")
public class UserOrderMetrics {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "lifetime_order_count", nullable = false)
    private int lifetimeOrderCount;

    @Column(name = "monthly_order_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyOrderValue;

    @Column(name = "metrics_month", nullable = false)
    private LocalDate metricsMonth;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public int getLifetimeOrderCount() {
        return lifetimeOrderCount;
    }

    public void setLifetimeOrderCount(int lifetimeOrderCount) {
        this.lifetimeOrderCount = lifetimeOrderCount;
    }

    public BigDecimal getMonthlyOrderValue() {
        return monthlyOrderValue;
    }

    public void setMonthlyOrderValue(BigDecimal monthlyOrderValue) {
        this.monthlyOrderValue = monthlyOrderValue;
    }

    public LocalDate getMetricsMonth() {
        return metricsMonth;
    }

    public void setMetricsMonth(LocalDate metricsMonth) {
        this.metricsMonth = metricsMonth;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
