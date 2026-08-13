package com.firstclub.membership.rule;

import com.firstclub.membership.entity.RuleType;
import com.firstclub.membership.entity.TierEligibilityRule;
import org.springframework.stereotype.Component;

@Component
public class MonthlyOrderValueRuleEvaluator implements TierEligibilityEvaluator {

    @Override
    public RuleType supportedType() {
        return RuleType.MONTHLY_ORDER_VALUE;
    }

    @Override
    public boolean isSatisfied(TierEligibilityRule rule, EligibilityContext context) {
        if (rule.getMinMonthlyOrderValue() == null) {
            return false;
        }
        return context.effectiveMonthlyOrderValue().compareTo(rule.getMinMonthlyOrderValue()) >= 0;
    }
}
