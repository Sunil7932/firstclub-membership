package com.firstclub.membership.repository;

import com.firstclub.membership.entity.TierEligibilityRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TierEligibilityRuleRepository extends JpaRepository<TierEligibilityRule, Long> {

    @Query("""
            select r from TierEligibilityRule r
            join fetch r.targetTier t
            where r.active = true and t.active = true
            """)
    List<TierEligibilityRule> findActiveWithTier();
}
