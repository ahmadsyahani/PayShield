package com.payshield.strategy;

import com.payshield.interfaces.FeeStrategy;

public final class FlatPromoFeeStrategy implements FeeStrategy {
    private final double discountRate;

    public FlatPromoFeeStrategy() {
        this(0.30);
    }

    public FlatPromoFeeStrategy(double discountRate) {
        if (!Double.isFinite(discountRate) || discountRate < 0 || discountRate > 1) {
            throw new IllegalArgumentException("Diskon harus antara 0 dan 1.");
        }
        this.discountRate = discountRate;
    }

    @Override
    public double calculateMerchantFee(double grossAmount, double baseChannelFee, double monthlyVolume) {
        return baseChannelFee * (1 - discountRate);
    }

    @Override
    public String getStrategyName() {
        return "Promo UMKM";
    }
}
