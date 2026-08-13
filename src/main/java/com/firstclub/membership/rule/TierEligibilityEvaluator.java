package com.firstclub.membership.rule;

import com.firstclub.membership.entity.RuleType;
import com.firstclub.membership.entity.TierEligibilityRule;

public interface TierEligibilityEvaluator {

    RuleType supportedType();

    boolean isSatisfied(TierEligibilityRule rule, EligibilityContext context);
}
