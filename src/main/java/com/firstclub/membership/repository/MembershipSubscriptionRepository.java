package com.firstclub.membership.repository;

import com.firstclub.membership.entity.MembershipSubscription;
import com.firstclub.membership.entity.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MembershipSubscriptionRepository extends JpaRepository<MembershipSubscription, Long> {

    @Query("""
            select s from MembershipSubscription s
            join fetch s.user
            join fetch s.plan
            join fetch s.tier t
            left join fetch t.benefits
            where s.user.id = :userId and s.status = :status
            """)
    Optional<MembershipSubscription> findByUserIdAndStatus(
            @Param("userId") Long userId,
            @Param("status") SubscriptionStatus status
    );

    boolean existsByUserIdAndStatus(Long userId, SubscriptionStatus status);

    Optional<MembershipSubscription> findFirstByUser_IdOrderByStartedAtDescIdDesc(Long userId);
}
