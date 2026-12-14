package com.payshield.model;

import com.payshield.enums.EntryType;

import java.time.LocalDateTime;

public final class LedgerEntry {
    private final String entryId;
    private final String transactionId;
    private final EntryType type;
    private final double amount;
    private final LocalDateTime timestamp;
    private final String description;

    LedgerEntry(String entryId, String transactionId, EntryType type, double amount, String description) {
        this.entryId = entryId;
        this.transactionId = transactionId;
        this.type = type;
        this.amount = amount;
        this.timestamp = LocalDateTime.now();
        this.description = description;
    }

    public String getEntryId() {
        return entryId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public EntryType getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getDescription() {
        return description;
    }
}
