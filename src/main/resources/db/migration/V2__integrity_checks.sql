-- Additional integrity rules. V1 remains unchanged for databases that already applied it.

ALTER TABLE membership_subscription
    ADD CONSTRAINT chk_subscription_status
        CHECK (status IN ('ACTIVE', 'CANCELLED', 'EXPIRED'));

ALTER TABLE membership_benefit
    ADD CONSTRAINT chk_discount_percent
        CHECK (discount_percent IS NULL OR (discount_percent >= 0 AND discount_percent <= 100));

ALTER TABLE membership_benefit
    ADD CONSTRAINT chk_benefit_type
        CHECK (benefit_type IN (
            'FREE_DELIVERY',
            'EXTRA_DISCOUNT',
            'EXCLUSIVE_DEALS',
            'EARLY_SALE_ACCESS',
            'PRIORITY_SUPPORT',
            'FASTER_DELIVERY',
            'EXCLUSIVE_COUPON'
        ));

ALTER TABLE tier_eligibility_rule
    ADD CONSTRAINT chk_rule_type
        CHECK (rule_type IN ('ORDER_COUNT', 'MONTHLY_ORDER_VALUE', 'COHORT'));
