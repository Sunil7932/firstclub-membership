package com.firstclub.membership.rule;

import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.RuleType;
import com.firstclub.membership.entity.TierEligibilityRule;
import com.firstclub.membership.exception.BusinessException;
import com.firstclub.membership.exception.ErrorCode;
import com.firstclub.membership.repository.TierEligibilityRuleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Evaluates persisted eligibility rules. A new rule type is added by implementing
 * {@link TierEligibilityEvaluator} as a Spring bean — this engine does not change.
 * A user qualifies for a tier if any active rule targeting that tier is satisfied (OR).
 * The highest-rank qualifying tier is returned.
 */
@Component
public class TierEvaluationEngine {

    private final TierEligibilityRuleRepository ruleRepository;
    private final Map<RuleType, TierEligibilityEvaluator> evaluators;

    public TierEvaluationEngine(TierEligibilityRuleRepository ruleRepository,
                                List<TierEligibilityEvaluator> evaluatorList) {
        this.ruleRepository = ruleRepository;
        this.evaluators = new EnumMap<>(RuleType.class);
        for (TierEligibilityEvaluator evaluator : evaluatorList) {
            this.evaluators.put(evaluator.supportedType(), evaluator);
        }
    }

    public Optional<MembershipTier> highestEligibleTier(EligibilityContext context) {
        List<TierEligibilityRule> rules = ruleRepository.findActiveWithTier();
        return rules.stream()
                .filter(rule -> isSatisfied(rule, context))
                .map(TierEligibilityRule::getTargetTier)
                .max(Comparator.comparingInt(MembershipTier::getRank));
    }

    private boolean isSatisfied(TierEligibilityRule rule, EligibilityContext context) {
        TierEligibilityEvaluator evaluator = evaluators.get(rule.getRuleType());
        if (evaluator == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_CONFIGURATION,
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No evaluator registered for rule type " + rule.getRuleType()
            );
        }
        return evaluator.isSatisfied(rule, context);
    }
}
