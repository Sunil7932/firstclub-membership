package com.firstclub.membership.dto;

import java.util.List;

public record TierResponse(
        String code,
        String name,
        int rank,
        List<BenefitResponse> benefits
) {
}
