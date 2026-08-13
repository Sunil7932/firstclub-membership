package com.firstclub.membership.rule;

import com.firstclub.membership.entity.RuleType;
import com.firstclub.membership.entity.TierEligibilityRule;
import org.springframework.stereotype.Component;

@Component
public class OrderCountRuleEvaluator implements TierEligibilityEvaluator {

    @Override
    public RuleType supportedType() {
        return RuleType.ORDER_COUNT;
    }

    /**
     * Configured {@code minOrderCount} is an inclusive minimum (X or more orders).
     * The PDF describes “number of orders more than X”; X is stored as that threshold.
     */
    @Override
    public boolean isSatisfied(TierEligibilityRule rule, EligibilityContext context) {
        if (rule.getMinOrderCount() == null) {
            return false;
        }
        return context.lifetimeOrderCount() >= rule.getMinOrderCount();
    }
}
