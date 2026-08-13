package com.firstclub.membership.service;

import com.firstclub.membership.dto.BenefitResponse;
import com.firstclub.membership.dto.MembershipResponse;
import com.firstclub.membership.dto.PlanResponse;
import com.firstclub.membership.dto.TierResponse;
import com.firstclub.membership.entity.MembershipBenefit;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipSubscription;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.SubscriptionStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Component
public class MembershipMapper {

    public PlanResponse toPlan(MembershipPlan plan) {
        return new PlanResponse(
                plan.getCode(),
                plan.getName(),
                plan.getDurationMonths(),
                plan.getPrice(),
                plan.getCurrency()
        );
    }

    public TierResponse toTier(MembershipTier tier) {
        return new TierResponse(
                tier.getCode(),
                tier.getName(),
                tier.getRank(),
                toBenefits(tier)
        );
    }

    public MembershipResponse toMembership(MembershipSubscription subscription, Instant now) {
        boolean expired = !subscription.getExpiresAt().isAfter(now)
                || subscription.getStatus() == SubscriptionStatus.EXPIRED;
        return new MembershipResponse(
                subscription.getId(),
                subscription.getUser().getId(),
                subscription.getPlan().getCode(),
                subscription.getPlan().getName(),
                subscription.getTier().getCode(),
                subscription.getTier().getName(),
                subscription.getStatus(),
                subscription.getStartedAt(),
                subscription.getExpiresAt(),
                subscription.getCancelledAt(),
                expired,
                toBenefits(subscription.getTier())
        );
    }

    private List<BenefitResponse> toBenefits(MembershipTier tier) {
        return tier.getBenefits().stream()
                .filter(MembershipBenefit::isActive)
                .sorted(Comparator.comparing(MembershipBenefit::getCode))
                .map(this::toBenefit)
                .toList();
    }

    private BenefitResponse toBenefit(MembershipBenefit benefit) {
        return new BenefitResponse(
                benefit.getCode(),
                benefit.getBenefitType(),
                benefit.getName(),
                benefit.getDescription(),
                benefit.getDiscountPercent(),
                benefit.getApplicableCategories(),
                benefit.getCouponCode()
        );
    }
}
