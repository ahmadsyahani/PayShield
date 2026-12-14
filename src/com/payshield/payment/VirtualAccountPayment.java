package com.payshield.payment;

import com.payshield.model.Transaction;

public final class VirtualAccountPayment extends PaymentMethod {
    private final String bankCode;
    private final String vaNumber;
    private final boolean expired;

    public VirtualAccountPayment(String methodId, String providerName, String bankCode, String vaNumber,
                                 boolean expired) {
        super(methodId, providerName);
        this.bankCode = bankCode;
        this.vaNumber = vaNumber;
        this.expired = expired;
    }

    @Override
    public boolean validate(double amount) {
        return isValidAmount(amount) && vaNumber != null && !vaNumber.isBlank() && !expired;
    }

    @Override
    public double calculateBaseFee(double amount) {
        return 4_000;
    }

    @Override
    public String processRefund(Transaction tx) {
        return "Manual Bank Transfer Reversal ke rekening bank " + bankCode;
    }

    @Override
    public String getChannelDetails() {
        return "Virtual Account " + bankCode;
    }
}
