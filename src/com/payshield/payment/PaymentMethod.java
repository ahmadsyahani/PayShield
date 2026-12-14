package com.payshield.payment;

import com.payshield.enums.TransactionStatus;
import com.payshield.interfaces.Processable;
import com.payshield.interfaces.Refundable;
import com.payshield.model.Transaction;

import java.util.Objects;

public abstract class PaymentMethod implements Processable, Refundable {
    private final String methodId;
    private final String providerName;

    public PaymentMethod(String methodId, String providerName) {
        this.methodId = Objects.requireNonNull(methodId);
        this.providerName = Objects.requireNonNull(providerName);
    }

    public String getMethodId() {
        return methodId;
    }

    public String getProviderName() {
        return providerName;
    }

    protected final boolean isValidAmount(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }

    @Override
    public boolean isRefundEligible(Transaction tx) {
        return tx != null && tx.getPaymentMethod() == this
                && tx.getStatus() == TransactionStatus.APPROVED;
    }

    public abstract String getChannelDetails();
}
