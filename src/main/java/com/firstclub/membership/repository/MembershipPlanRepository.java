package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, Long> {

    List<MembershipPlan> findByActiveTrueOrderByDurationMonthsAsc();

    Optional<MembershipPlan> findByCodeAndActiveTrue(String code);

    Optional<MembershipPlan> findByCode(String code);
}
