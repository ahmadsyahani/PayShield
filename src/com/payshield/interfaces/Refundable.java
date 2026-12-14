package com.payshield.interfaces;

import com.payshield.model.Transaction;

public interface Refundable {
    boolean isRefundEligible(Transaction tx);

    String processRefund(Transaction tx);
}
