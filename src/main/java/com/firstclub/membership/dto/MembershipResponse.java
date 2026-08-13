package com.firstclub.membership.dto;

import com.firstclub.membership.entity.SubscriptionStatus;

import java.time.Instant;
import java.util.List;

public record MembershipResponse(
        Long subscriptionId,
        Long userId,
        String planCode,
        String planName,
        String tierCode,
        String tierName,
        SubscriptionStatus status,
        Instant startedAt,
        Instant expiresAt,
        Instant cancelledAt,
        boolean expired,
        List<BenefitResponse> benefits
) {
}
