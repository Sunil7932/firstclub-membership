package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipBenefit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MembershipBenefitRepository extends JpaRepository<MembershipBenefit, Long> {

    Optional<MembershipBenefit> findByCode(String code);
}
