package com.payshield.model;

import com.payshield.enums.TransactionStatus;
import com.payshield.payment.PaymentMethod;

import java.time.LocalDateTime;
import java.util.Objects;

public final class Transaction {
    private final String transactionId;
    private final String customerId;
    private final String ipAddress;
    private final double grossAmount;
    private final LocalDateTime timestamp;
    private final MerchantAccount merchant;
    private final PaymentMethod paymentMethod;
    private double feeAmount;
    private double netAmount;
    private int riskScore;
    private TransactionStatus status = TransactionStatus.PENDING;

    public Transaction(String transactionId, String customerId, String ipAddress, double grossAmount,
                       MerchantAccount merchant, PaymentMethod paymentMethod) {
        this(transactionId, customerId, ipAddress, grossAmount, merchant, paymentMethod, LocalDateTime.now());
    }

    public Transaction(String transactionId, String customerId, String ipAddress, double grossAmount,
                       MerchantAccount merchant, PaymentMethod paymentMethod, LocalDateTime timestamp) {
        this.transactionId = Objects.requireNonNull(transactionId).strip();
        this.customerId = Objects.requireNonNull(customerId).strip();
        this.ipAddress = Objects.requireNonNull(ipAddress).strip();
        if (this.transactionId.isEmpty() || this.customerId.isEmpty() || this.ipAddress.isEmpty()) {
            throw new IllegalArgumentException("ID transaksi, ID pelanggan, dan IP wajib diisi.");
        }
        if (!Double.isFinite(grossAmount) || grossAmount <= 0) {
            throw new IllegalArgumentException("Nominal harus positif dan terbatas.");
        }
        this.grossAmount = grossAmount;
        this.merchant = Objects.requireNonNull(merchant);
        this.paymentMethod = Objects.requireNonNull(paymentMethod);
        this.timestamp = Objects.requireNonNull(timestamp);
    }

    public void markApproved(double fee, double net) {
        markApproved(fee, net, riskScore);
    }

    public void markApproved(double fee, double net, int score) {
        requireScreenable();
        if (!Double.isFinite(fee) || !Double.isFinite(net) || fee < 0 || net < 0
                || fee > grossAmount || net > grossAmount || score < 0) {
            throw new IllegalArgumentException("Biaya, dana bersih, atau skor tidak valid.");
        }
        feeAmount = fee;
        netAmount = net;
        riskScore = score;
        status = TransactionStatus.APPROVED;
    }

    public void markOtpChallenge(int score) {
        if (status != TransactionStatus.PENDING) {
            throw new IllegalStateException("OTP hanya untuk transaksi PENDING.");
        }
        markScreeningResult(TransactionStatus.OTP_CHALLENGE, score);
    }

    public void markRejectedFraud(int score) {
        requireScreenable();
        markScreeningResult(TransactionStatus.REJECTED_FRAUD, score);
    }

    public void markRefunded() {
        if (status != TransactionStatus.APPROVED) {
            throw new IllegalStateException("Refund hanya untuk transaksi APPROVED.");
        }
        status = TransactionStatus.REFUNDED;
    }

    private void requireScreenable() {
        if (status != TransactionStatus.PENDING && status != TransactionStatus.OTP_CHALLENGE) {
            throw new IllegalStateException("Status transaksi sudah final.");
        }
    }

    private void markScreeningResult(TransactionStatus result, int score) {
        if (score < 0) {
            throw new IllegalArgumentException("Skor risiko tidak boleh negatif.");
        }
        riskScore = score;
        status = result;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public double getGrossAmount() {
        return grossAmount;
    }

    public double getFeeAmount() {
        return feeAmount;
    }

    public double getNetAmount() {
        return netAmount;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public MerchantAccount getMerchant() {
        return merchant;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }
}
