package com.payshield.fraud;

import java.util.ArrayList;
import java.util.List;

public final class FraudCheckResult {
    private int riskScore;
    private final List<String> reasons = new ArrayList<>();

    public void addRisk(int points, String reason) {
        if (points <= 0 || reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Poin risiko dan alasan wajib valid.");
        }
        riskScore = Math.addExact(riskScore, points);
        reasons.add(reason);
    }

    public int getRiskScore() {
        return riskScore;
    }

    public List<String> getReasons() {
        return List.copyOf(reasons);
    }
}
