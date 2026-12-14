package com.payshield.model;

import com.payshield.interfaces.FeeStrategy;

import java.util.Objects;

public final class MerchantAccount {
    private final String merchantId;
    private final String businessName;
    private final SettlementLedger ledger;
    private FeeStrategy feeStrategy;

    public MerchantAccount(String merchantId, String businessName, FeeStrategy feeStrategy) {
        this.merchantId = Objects.requireNonNull(merchantId).strip();
        this.businessName = Objects.requireNonNull(businessName).strip();
        if (this.merchantId.isEmpty() || this.businessName.isEmpty()) {
            throw new IllegalArgumentException("ID dan nama merchant wajib diisi.");
        }
        ledger = new SettlementLedger("LEDGER-" + this.merchantId);
        setFeeStrategy(feeStrategy);
    }

    public String getMerchantId() {
        return merchantId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public SettlementLedger getLedger() {
        return ledger;
    }

    public FeeStrategy getFeeStrategy() {
        return feeStrategy;
    }

    public void setFeeStrategy(FeeStrategy feeStrategy) {
        this.feeStrategy = Objects.requireNonNull(feeStrategy);
    }
}
