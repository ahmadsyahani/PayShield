package com.payshield.observer;

import com.payshield.enums.TransactionStatus;
import com.payshield.interfaces.TransactionObserver;
import com.payshield.model.Transaction;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class SecurityAuditLogger implements TransactionObserver {
    private final List<String> auditLogs = new ArrayList<>();

    @Override
    public void onTransactionEvent(Transaction tx, String eventMessage) {
        String severity = tx.getStatus() == TransactionStatus.REJECTED_FRAUD ? "ALERT" : "INFO";
        auditLogs.add("%s [%s] %s %s (risiko %d) | %s".formatted(
                LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), severity,
                tx.getTransactionId(), tx.getStatus(), tx.getRiskScore(), eventMessage));
    }

    public List<String> getAuditLogs() {
        return List.copyOf(auditLogs);
    }
}
