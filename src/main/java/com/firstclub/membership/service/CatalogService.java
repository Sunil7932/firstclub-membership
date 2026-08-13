package com.firstclub.membership.service;

import com.firstclub.membership.dto.CatalogResponse;
import com.firstclub.membership.repository.MembershipPlanRepository;
import com.firstclub.membership.repository.MembershipTierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

    private final MembershipPlanRepository planRepository;
    private final MembershipTierRepository tierRepository;
    private final MembershipMapper mapper;

    public CatalogService(MembershipPlanRepository planRepository,
                          MembershipTierRepository tierRepository,
                          MembershipMapper mapper) {
        this.planRepository = planRepository;
        this.tierRepository = tierRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public CatalogResponse getCatalog() {
        return new CatalogResponse(
                planRepository.findByActiveTrueOrderByDurationMonthsAsc().stream().map(mapper::toPlan).toList(),
                tierRepository.findActiveWithBenefits().stream().map(mapper::toTier).toList()
        );
    }
}
