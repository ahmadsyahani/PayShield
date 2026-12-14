package com.payshield.fraud;

import com.payshield.model.Transaction;

import java.util.List;

public final class HighAmountRule extends FraudRule {
    private final double thresholdAmount;

    public HighAmountRule() {
        this(5_000_000);
    }

    public HighAmountRule(double thresholdAmount) {
        super("High Amount");
        if (!Double.isFinite(thresholdAmount) || thresholdAmount <= 0) {
            throw new IllegalArgumentException("Ambang nominal harus positif dan terbatas.");
        }
        this.thresholdAmount = thresholdAmount;
    }

    @Override
    protected void applyRule(Transaction tx, List<Transaction> history, FraudCheckResult result) {
        if (tx.getGrossAmount() > thresholdAmount) {
            result.addRisk(40, "Nominal transaksi melebihi batas wajar (High Amount)");
        }
    }
}
