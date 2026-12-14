package com.payshield.fraud;

import com.payshield.model.Transaction;

import java.util.List;
import java.util.Objects;

public abstract class FraudRule {
    private final String ruleName;
    protected FraudRule nextRule;

    protected FraudRule(String ruleName) {
        this.ruleName = Objects.requireNonNull(ruleName);
    }

    public FraudRule setNext(FraudRule nextRule) {
        for (FraudRule rule = nextRule; rule != null; rule = rule.nextRule) {
            if (rule == this) {
                throw new IllegalArgumentException("Rantai aturan fraud tidak boleh melingkar.");
            }
        }
        this.nextRule = nextRule;
        return nextRule;
    }

    public String getRuleName() {
        return ruleName;
    }

    public final void evaluate(Transaction tx, List<Transaction> history, FraudCheckResult result) {
        applyRule(tx, history, result);
        if (nextRule != null) {
            nextRule.evaluate(tx, history, result);
        }
    }

    protected abstract void applyRule(Transaction tx, List<Transaction> history, FraudCheckResult result);
}
