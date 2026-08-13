package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MembershipTierRepository extends JpaRepository<MembershipTier, Long> {

    @Query("""
            select distinct t from MembershipTier t
            left join fetch t.benefits b
            where t.active = true
            order by t.rank asc
            """)
    List<MembershipTier> findActiveWithBenefits();

    Optional<MembershipTier> findByCodeAndActiveTrue(String code);

    Optional<MembershipTier> findByCode(String code);
}
