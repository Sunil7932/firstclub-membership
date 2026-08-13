package com.firstclub.membership.rule;

import com.firstclub.membership.entity.RuleType;
import com.firstclub.membership.entity.TierEligibilityRule;
import org.springframework.stereotype.Component;

@Component
public class CohortRuleEvaluator implements TierEligibilityEvaluator {

    @Override
    public RuleType supportedType() {
        return RuleType.COHORT;
    }

    @Override
    public boolean isSatisfied(TierEligibilityRule rule, EligibilityContext context) {
        if (rule.getCohortCode() == null || rule.getCohortCode().isBlank()) {
            return false;
        }
        return rule.getCohortCode().equalsIgnoreCase(context.cohortCode());
    }
}
