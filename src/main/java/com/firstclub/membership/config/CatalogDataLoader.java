package com.firstclub.membership.config;

import com.firstclub.membership.entity.AppUser;
import com.firstclub.membership.entity.BenefitType;
import com.firstclub.membership.entity.MembershipBenefit;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.RuleType;
import com.firstclub.membership.entity.TierEligibilityRule;
import com.firstclub.membership.repository.AppUserRepository;
import com.firstclub.membership.repository.MembershipBenefitRepository;
import com.firstclub.membership.repository.MembershipPlanRepository;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.TierEligibilityRuleRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;

/**
 * Loads demo catalog, users, benefits, and eligibility rules when the database is empty.
 * Business values live in the database so they can be changed without code changes.
 */
@Component
public class CatalogDataLoader implements ApplicationRunner {

    private final MembershipPlanRepository planRepository;
    private final MembershipTierRepository tierRepository;
    private final MembershipBenefitRepository benefitRepository;
    private final TierEligibilityRuleRepository ruleRepository;
    private final AppUserRepository userRepository;
    private final Clock clock;

    public CatalogDataLoader(MembershipPlanRepository planRepository,
                             MembershipTierRepository tierRepository,
                             MembershipBenefitRepository benefitRepository,
                             TierEligibilityRuleRepository ruleRepository,
                             AppUserRepository userRepository,
                             Clock clock) {
        this.planRepository = planRepository;
        this.tierRepository = tierRepository;
        this.benefitRepository = benefitRepository;
        this.ruleRepository = ruleRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (planRepository.count() > 0) {
            return;
        }

        MembershipPlan monthly = plan("MONTHLY", "Monthly", 1, "299.00");
        MembershipPlan quarterly = plan("QUARTERLY", "Quarterly", 3, "799.00");
        MembershipPlan yearly = plan("YEARLY", "Yearly", 12, "2499.00");
        planRepository.saveAll(Set.of(monthly, quarterly, yearly));

        MembershipBenefit freeDelivery = benefit("FREE_DELIVERY", BenefitType.FREE_DELIVERY,
                "Free delivery", "Free delivery on eligible orders", null, "GROCERY,ESSENTIALS", null);
        MembershipBenefit discount5 = benefit("DISCOUNT_5", BenefitType.EXTRA_DISCOUNT,
                "5% extra discount", "Extra discount on selected categories", "5.00", "GROCERY", null);
        MembershipBenefit discount10 = benefit("DISCOUNT_10", BenefitType.EXTRA_DISCOUNT,
                "10% extra discount", "Higher extra discount on selected categories", "10.00", "GROCERY,BEAUTY", null);
        MembershipBenefit discount15 = benefit("DISCOUNT_15", BenefitType.EXTRA_DISCOUNT,
                "15% extra discount", "Highest extra discount on selected categories", "15.00", "GROCERY,BEAUTY,ELECTRONICS", null);
        MembershipBenefit deals = benefit("EXCLUSIVE_DEALS", BenefitType.EXCLUSIVE_DEALS,
                "Exclusive deals", "Access to exclusive deals", null, null, null);
        MembershipBenefit earlyAccess = benefit("EARLY_SALE_ACCESS", BenefitType.EARLY_SALE_ACCESS,
                "Early sale access", "Early access to sales", null, null, null);
        MembershipBenefit prioritySupport = benefit("PRIORITY_SUPPORT", BenefitType.PRIORITY_SUPPORT,
                "Priority support", "Priority support for premium members", null, null, null);
        MembershipBenefit fasterDelivery = benefit("FASTER_DELIVERY", BenefitType.FASTER_DELIVERY,
                "Faster delivery", "Faster delivery window for this tier", null, null, null);
        MembershipBenefit coupon = benefit("EXCLUSIVE_COUPON", BenefitType.EXCLUSIVE_COUPON,
                "Exclusive coupon", "Membership-side representation of an exclusive coupon", null, null, "FC-PLAT-500");
        benefitRepository.saveAll(Set.of(freeDelivery, discount5, discount10, discount15, deals, earlyAccess,
                prioritySupport, fasterDelivery, coupon));

        MembershipTier silver = tier("SILVER", "Silver", 1);
        silver.getBenefits().addAll(Set.of(discount5, deals));
        MembershipTier gold = tier("GOLD", "Gold", 2);
        gold.getBenefits().addAll(Set.of(freeDelivery, discount10, deals, earlyAccess));
        MembershipTier platinum = tier("PLATINUM", "Platinum", 3);
        platinum.getBenefits().addAll(Set.of(freeDelivery, discount15, deals, earlyAccess, prioritySupport,
                fasterDelivery, coupon));
        tierRepository.saveAll(Set.of(silver, gold, platinum));

        ruleRepository.save(orderCountRule(gold, 10));
        ruleRepository.save(monthlyValueRule(gold, "5000.00"));
        ruleRepository.save(orderCountRule(platinum, 25));
        ruleRepository.save(monthlyValueRule(platinum, "15000.00"));
        ruleRepository.save(cohortRule(platinum, "PREMIUM"));

        Instant now = clock.instant();
        userRepository.save(user("alice@firstclub.test", "Alice Member", null, now));
        userRepository.save(user("bob@firstclub.test", "Bob Premium", "PREMIUM", now));
        userRepository.save(user("cara@firstclub.test", "Cara Shopper", null, now));
    }

    private MembershipPlan plan(String code, String name, int months, String price) {
        MembershipPlan plan = new MembershipPlan();
        plan.setCode(code);
        plan.setName(name);
        plan.setDurationMonths(months);
        plan.setPrice(new BigDecimal(price));
        plan.setCurrency("INR");
        plan.setActive(true);
        return plan;
    }

    private MembershipTier tier(String code, String name, int rank) {
        MembershipTier tier = new MembershipTier();
        tier.setCode(code);
        tier.setName(name);
        tier.setRank(rank);
        tier.setActive(true);
        return tier;
    }

    private MembershipBenefit benefit(String code, BenefitType type, String name, String description,
                                      String discount, String categories, String couponCode) {
        MembershipBenefit benefit = new MembershipBenefit();
        benefit.setCode(code);
        benefit.setBenefitType(type);
        benefit.setName(name);
        benefit.setDescription(description);
        benefit.setDiscountPercent(discount == null ? null : new BigDecimal(discount));
        benefit.setApplicableCategories(categories);
        benefit.setCouponCode(couponCode);
        benefit.setActive(true);
        return benefit;
    }

    private TierEligibilityRule orderCountRule(MembershipTier tier, int minOrders) {
        TierEligibilityRule rule = new TierEligibilityRule();
        rule.setRuleType(RuleType.ORDER_COUNT);
        rule.setTargetTier(tier);
        rule.setMinOrderCount(minOrders);
        rule.setActive(true);
        return rule;
    }

    private TierEligibilityRule monthlyValueRule(MembershipTier tier, String minValue) {
        TierEligibilityRule rule = new TierEligibilityRule();
        rule.setRuleType(RuleType.MONTHLY_ORDER_VALUE);
        rule.setTargetTier(tier);
        rule.setMinMonthlyOrderValue(new BigDecimal(minValue));
        rule.setActive(true);
        return rule;
    }

    private TierEligibilityRule cohortRule(MembershipTier tier, String cohort) {
        TierEligibilityRule rule = new TierEligibilityRule();
        rule.setRuleType(RuleType.COHORT);
        rule.setTargetTier(tier);
        rule.setCohortCode(cohort);
        rule.setActive(true);
        return rule;
    }

    private AppUser user(String email, String name, String cohort, Instant createdAt) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setFullName(name);
        user.setCohortCode(cohort);
        user.setCreatedAt(createdAt);
        return user;
    }
}
