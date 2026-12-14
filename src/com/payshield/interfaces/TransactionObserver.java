package com.payshield.interfaces;

import com.payshield.model.Transaction;

public interface TransactionObserver {
    void onTransactionEvent(Transaction tx, String eventMessage);
}
