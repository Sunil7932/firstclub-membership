package com.firstclub.membership.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "tier_eligibility_rule")
public class TierEligibilityRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 64)
    private RuleType ruleType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_tier_id", nullable = false)
    private MembershipTier targetTier;

    @Column(name = "min_order_count")
    private Integer minOrderCount;

    @Column(name = "min_monthly_order_value", precision = 12, scale = 2)
    private BigDecimal minMonthlyOrderValue;

    @Column(name = "cohort_code")
    private String cohortCode;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public RuleType getRuleType() {
        return ruleType;
    }

    public void setRuleType(RuleType ruleType) {
        this.ruleType = ruleType;
    }

    public MembershipTier getTargetTier() {
        return targetTier;
    }

    public void setTargetTier(MembershipTier targetTier) {
        this.targetTier = targetTier;
    }

    public Integer getMinOrderCount() {
        return minOrderCount;
    }

    public void setMinOrderCount(Integer minOrderCount) {
        this.minOrderCount = minOrderCount;
    }

    public BigDecimal getMinMonthlyOrderValue() {
        return minMonthlyOrderValue;
    }

    public void setMinMonthlyOrderValue(BigDecimal minMonthlyOrderValue) {
        this.minMonthlyOrderValue = minMonthlyOrderValue;
    }

    public String getCohortCode() {
        return cohortCode;
    }

    public void setCohortCode(String cohortCode) {
        this.cohortCode = cohortCode;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
