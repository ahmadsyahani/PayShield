package com.payshield.payment;

import com.payshield.model.Transaction;

public final class QRISPayment extends PaymentMethod {
    private final String nmid;
    private final String eWalletApp;

    public QRISPayment(String methodId, String providerName, String nmid, String eWalletApp) {
        super(methodId, providerName);
        this.nmid = nmid;
        this.eWalletApp = eWalletApp;
    }

    @Override
    public boolean validate(double amount) {
        return isValidAmount(amount) && amount <= 10_000_000 && nmid != null && !nmid.isBlank();
    }

    @Override
    public double calculateBaseFee(double amount) {
        return 0.007 * amount;
    }

    @Override
    public String processRefund(Transaction tx) {
        return "Auto-Refund saldo e-wallet " + eWalletApp + " via NMID " + nmid;
    }

    @Override
    public String getChannelDetails() {
        return "QRIS " + eWalletApp + " / " + nmid;
    }
}
