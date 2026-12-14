package com.payshield.fraud;

import com.payshield.model.Transaction;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BlacklistRule extends FraudRule {
    private final Set<String> blacklistedEntities = new HashSet<>();

    public BlacklistRule() {
        super("Blacklist");
    }

    public void addToBlacklist(String entity) {
        if (entity == null || entity.isBlank()) {
            throw new IllegalArgumentException("Isi ID pelanggan atau IP.");
        }
        blacklistedEntities.add(entity.strip());
    }

    @Override
    protected void applyRule(Transaction tx, List<Transaction> history, FraudCheckResult result) {
        if (blacklistedEntities.contains(tx.getCustomerId()) || blacklistedEntities.contains(tx.getIpAddress())) {
            result.addRisk(100, "Entitas masuk daftar hitam (Blacklist)");
        }
    }
}
