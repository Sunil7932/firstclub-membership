package com.firstclub.membership.service;

import com.firstclub.membership.dto.ChangeTierRequest;
import com.firstclub.membership.dto.MembershipResponse;
import com.firstclub.membership.dto.SubscribeRequest;
import com.firstclub.membership.entity.AppUser;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipSubscription;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.SubscriptionStatus;
import com.firstclub.membership.entity.UserOrderMetrics;
import com.firstclub.membership.exception.BusinessException;
import com.firstclub.membership.exception.ErrorCode;
import com.firstclub.membership.repository.AppUserRepository;
import com.firstclub.membership.repository.MembershipPlanRepository;
import com.firstclub.membership.repository.MembershipSubscriptionRepository;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.UserOrderMetricsRepository;
import com.firstclub.membership.rule.EligibilityContext;
import com.firstclub.membership.rule.TierEvaluationEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class MembershipService {

    private static final Logger log = LoggerFactory.getLogger(MembershipService.class);

    private final AppUserRepository userRepository;
    private final MembershipPlanRepository planRepository;
    private final MembershipTierRepository tierRepository;
    private final MembershipSubscriptionRepository subscriptionRepository;
    private final UserOrderMetricsRepository metricsRepository;
    private final TierEvaluationEngine tierEvaluationEngine;
    private final MembershipMapper mapper;
    private final Clock clock;

    public MembershipService(AppUserRepository userRepository,
                             MembershipPlanRepository planRepository,
                             MembershipTierRepository tierRepository,
                             MembershipSubscriptionRepository subscriptionRepository,
                             UserOrderMetricsRepository metricsRepository,
                             TierEvaluationEngine tierEvaluationEngine,
                             MembershipMapper mapper,
                             Clock clock) {
        this.userRepository = userRepository;
        this.planRepository = planRepository;
        this.tierRepository = tierRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.metricsRepository = metricsRepository;
        this.tierEvaluationEngine = tierEvaluationEngine;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public MembershipResponse subscribe(Long userId, SubscribeRequest request) {
        Instant now = clock.instant();
        AppUser user = requireUser(userId, true);
        expireIfNeeded(findActive(userId), now);

        if (subscriptionRepository.existsByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE)) {
            throw new BusinessException(
                    ErrorCode.INVALID_SUBSCRIPTION,
                    HttpStatus.CONFLICT,
                    "User already has an active membership"
            );
        }

        MembershipPlan plan = planRepository.findByCodeAndActiveTrue(normalizeCode(request.planCode()))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.PLAN_NOT_FOUND,
                        HttpStatus.NOT_FOUND,
                        "Unknown or inactive plan: " + request.planCode()
                ));
        MembershipTier tier = requireActiveTier(request.tierCode());

        MembershipSubscription subscription = new MembershipSubscription();
        subscription.setUser(user);
        subscription.setPlan(plan);
        subscription.setTier(tier);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setStartedAt(now);
        subscription.setExpiresAt(expiryFor(plan, now));
        subscription.setCreatedAt(now);
        subscription.setUpdatedAt(now);
        MembershipSubscription saved = subscriptionRepository.save(subscription);
        log.info("User {} subscribed to plan {} tier {}, expires at {}",
                userId, plan.getCode(), tier.getCode(), saved.getExpiresAt());
        return mapper.toMembership(saved, now);
    }

    @Transactional
    public MembershipResponse upgrade(Long userId, ChangeTierRequest request) {
        return changeTier(userId, request.tierCode(), true);
    }

    @Transactional
    public MembershipResponse downgrade(Long userId, ChangeTierRequest request) {
        return changeTier(userId, request.tierCode(), false);
    }

    @Transactional
    public MembershipResponse cancel(Long userId) {
        Instant now = clock.instant();
        requireUser(userId, true);
        MembershipSubscription subscription = findActive(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INVALID_CANCELLATION,
                        HttpStatus.CONFLICT,
                        "No active membership to cancel for user " + userId
                ));
        expireIfNeeded(Optional.of(subscription), now);
        if (subscription.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.INVALID_CANCELLATION,
                    HttpStatus.CONFLICT,
                    "Membership is no longer active and cannot be cancelled"
            );
        }
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setCancelledAt(now);
        subscription.setUpdatedAt(now);
        log.info("User {} cancelled subscription {}", userId, subscription.getId());
        return mapper.toMembership(subscription, now);
    }

    @Transactional
    public MembershipResponse getCurrent(Long userId) {
        Instant now = clock.instant();
        requireUser(userId, false);
        MembershipSubscription subscription = subscriptionRepository
                .findFirstByUser_IdOrderByStartedAtDescIdDesc(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.MEMBERSHIP_NOT_FOUND,
                        HttpStatus.NOT_FOUND,
                        "No membership for user " + userId
                ));
        expireIfNeeded(Optional.of(subscription), now);
        return mapper.toMembership(subscription, now);
    }

    /**
     * Applies persisted eligibility rules and moves the member to the highest qualifying tier.
     * If no rule matches, the current tier is left unchanged.
     */
    @Transactional
    public MembershipResponse evaluateTier(Long userId) {
        Instant now = clock.instant();
        AppUser user = requireUser(userId, true);
        MembershipSubscription subscription = requireActive(userId, now);

        Optional<MembershipTier> eligible = tierEvaluationEngine.highestEligibleTier(toContext(user, now));
        if (eligible.isPresent() && !eligible.get().getId().equals(subscription.getTier().getId())) {
            subscription.setTier(eligible.get());
            subscription.setUpdatedAt(now);
            log.info("User {} tier evaluated to {}", userId, eligible.get().getCode());
        }
        return mapper.toMembership(subscription, now);
    }

    private MembershipResponse changeTier(Long userId, String targetTierCode, boolean upgrade) {
        Instant now = clock.instant();
        requireUser(userId, true);
        MembershipSubscription subscription = requireActive(userId, now);
        MembershipTier target = requireActiveTier(targetTierCode);
        MembershipTier current = subscription.getTier();

        if (target.getId().equals(current.getId())) {
            throw new BusinessException(
                    ErrorCode.INVALID_TIER_TRANSITION,
                    HttpStatus.BAD_REQUEST,
                    "Membership is already on tier " + target.getCode()
            );
        }
        if (upgrade && target.getRank() <= current.getRank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_TIER_TRANSITION,
                    HttpStatus.BAD_REQUEST,
                    "Upgrade target must have a higher rank than " + current.getCode()
            );
        }
        if (!upgrade && target.getRank() >= current.getRank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_TIER_TRANSITION,
                    HttpStatus.BAD_REQUEST,
                    "Downgrade target must have a lower rank than " + current.getCode()
            );
        }

        subscription.setTier(target);
        subscription.setUpdatedAt(now);
        log.info("User {} {} from {} to {}", userId, upgrade ? "upgraded" : "downgraded",
                current.getCode(), target.getCode());
        return mapper.toMembership(subscription, now);
    }

    private MembershipSubscription requireActive(Long userId, Instant now) {
        MembershipSubscription subscription = findActive(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.MEMBERSHIP_NOT_FOUND,
                        HttpStatus.NOT_FOUND,
                        "No active membership for user " + userId
                ));
        expireIfNeeded(Optional.of(subscription), now);
        if (subscription.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.INVALID_SUBSCRIPTION,
                    HttpStatus.CONFLICT,
                    "Membership is no longer active"
            );
        }
        return subscription;
    }

    private void expireIfNeeded(Optional<MembershipSubscription> maybeSubscription, Instant now) {
        maybeSubscription.ifPresent(subscription -> {
            if (subscription.getStatus() == SubscriptionStatus.ACTIVE
                    && !subscription.getExpiresAt().isAfter(now)) {
                subscription.setStatus(SubscriptionStatus.EXPIRED);
                subscription.setUpdatedAt(now);
                log.info("Subscription {} for user {} marked EXPIRED",
                        subscription.getId(), subscription.getUser().getId());
            }
        });
    }

    private Optional<MembershipSubscription> findActive(Long userId) {
        return subscriptionRepository.findByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE);
    }

    private AppUser requireUser(Long userId, boolean lockForUpdate) {
        Optional<AppUser> found = lockForUpdate
                ? userRepository.findByIdForUpdate(userId)
                : userRepository.findById(userId);
        return found.orElseThrow(() -> new BusinessException(
                ErrorCode.USER_NOT_FOUND,
                HttpStatus.NOT_FOUND,
                "Unknown user: " + userId
        ));
    }

    private MembershipTier requireActiveTier(String code) {
        return tierRepository.findByCodeAndActiveTrue(normalizeCode(code))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.TIER_NOT_FOUND,
                        HttpStatus.NOT_FOUND,
                        "Unknown or inactive tier: " + code
                ));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private Instant expiryFor(MembershipPlan plan, Instant startedAt) {
        return ZonedDateTime.ofInstant(startedAt, ZoneOffset.UTC)
                .plusMonths(plan.getDurationMonths())
                .toInstant();
    }

    private EligibilityContext toContext(AppUser user, Instant now) {
        YearMonth currentMonth = YearMonth.from(now.atZone(ZoneOffset.UTC));
        Optional<UserOrderMetrics> metrics = metricsRepository.findById(user.getId());
        int orderCount = metrics.map(UserOrderMetrics::getLifetimeOrderCount).orElse(0);
        BigDecimal monthlyValue = metrics.map(UserOrderMetrics::getMonthlyOrderValue).orElse(BigDecimal.ZERO);
        YearMonth metricsMonth = metrics
                .map(m -> YearMonth.from(m.getMetricsMonth()))
                .orElse(null);
        return new EligibilityContext(orderCount, monthlyValue, metricsMonth, currentMonth, user.getCohortCode());
    }
}
