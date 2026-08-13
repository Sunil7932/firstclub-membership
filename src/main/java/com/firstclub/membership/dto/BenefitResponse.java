package com.firstclub.membership.dto;

import com.firstclub.membership.entity.BenefitType;

import java.math.BigDecimal;

public record BenefitResponse(
        String code,
        BenefitType benefitType,
        String name,
        String description,
        BigDecimal discountPercent,
        String applicableCategories,
        String couponCode
) {
}
