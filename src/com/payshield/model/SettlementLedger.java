package com.payshield.model;

import com.payshield.enums.EntryType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class SettlementLedger {
    private final String ledgerId;
    private BigDecimal currentBalance = BigDecimal.ZERO;
    private BigDecimal totalProcessedVolume = BigDecimal.ZERO;
    private final List<LedgerEntry> entries = new ArrayList<>();

    SettlementLedger(String ledgerId) {
        this.ledgerId = ledgerId;
    }

    public void credit(String txId, double grossAmount, double netAmount, String note) {
        if (!Double.isFinite(grossAmount) || grossAmount <= 0 || !validAmount(netAmount)
                || netAmount > grossAmount) {
            throw new IllegalArgumentException("Nominal kredit ledger tidak valid.");
        }
        addEntry(txId, EntryType.CREDIT, netAmount, note);
        currentBalance = currentBalance.add(BigDecimal.valueOf(netAmount));
        totalProcessedVolume = totalProcessedVolume.add(BigDecimal.valueOf(grossAmount));
    }

    public boolean canDebit(double amount) {
        return validAmount(amount) && currentBalance.compareTo(BigDecimal.valueOf(amount)) >= 0;
    }

    public void debit(String txId, double amount, String note) {
        if (!canDebit(amount)) {
            throw new IllegalArgumentException("Nominal debit tidak valid atau saldo tidak cukup.");
        }
        addEntry(txId, EntryType.DEBIT, amount, note);
        currentBalance = currentBalance.subtract(BigDecimal.valueOf(amount));
    }

    private static boolean validAmount(double amount) {
        return Double.isFinite(amount) && amount >= 0;
    }

    private void addEntry(String txId, EntryType type, double amount, String note) {
        String entryId = ledgerId + "-" + (entries.size() + 1);
        entries.add(new LedgerEntry(entryId, txId, type, amount, note));
    }

    public double getCurrentBalance() {
        return currentBalance.doubleValue();
    }

    public double getTotalProcessedVolume() {
        return totalProcessedVolume.doubleValue();
    }

    public List<LedgerEntry> getEntries() {
        return List.copyOf(entries);
    }
}
