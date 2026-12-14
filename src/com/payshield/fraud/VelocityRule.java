package com.payshield.fraud;

import com.payshield.model.Transaction;

import java.time.LocalDateTime;
import java.util.List;

public final class VelocityRule extends FraudRule {
    private final int maxTxPerWindow;
    private final int windowMinutes;

    public VelocityRule() {
        this(3, 5);
    }

    public VelocityRule(int maxTxPerWindow, int windowMinutes) {
        super("Velocity");
        if (maxTxPerWindow < 1 || windowMinutes < 1) {
            throw new IllegalArgumentException("Batas transaksi dan jendela waktu harus positif.");
        }
        this.maxTxPerWindow = maxTxPerWindow;
        this.windowMinutes = windowMinutes;
    }

    @Override
    protected void applyRule(Transaction tx, List<Transaction> history, FraudCheckResult result) {
        LocalDateTime cutoff = tx.getTimestamp().minusMinutes(windowMinutes);
        int attempts = 1;
        for (Transaction previous : history) {
            if (!previous.getTransactionId().equals(tx.getTransactionId())
                    && previous.getCustomerId().equals(tx.getCustomerId())
                    && !previous.getTimestamp().isBefore(cutoff)
                    && !previous.getTimestamp().isAfter(tx.getTimestamp())) {
                attempts++;
                if (attempts > maxTxPerWindow) {
                    result.addRisk(50, "Frekuensi transaksi melebihi batas (Velocity Anomaly)");
                    return;
                }
            }
        }
    }
}
