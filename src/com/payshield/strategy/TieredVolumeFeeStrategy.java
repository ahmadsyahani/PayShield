package com.payshield.strategy;

import com.payshield.interfaces.FeeStrategy;

public final class TieredVolumeFeeStrategy implements FeeStrategy {
    private final double volumeThreshold;

    public TieredVolumeFeeStrategy() {
        this(20_000_000);
    }

    public TieredVolumeFeeStrategy(double volumeThreshold) {
        if (!Double.isFinite(volumeThreshold) || volumeThreshold < 0) {
            throw new IllegalArgumentException("Ambang volume harus bernilai nol atau lebih.");
        }
        this.volumeThreshold = volumeThreshold;
    }

    @Override
    public double calculateMerchantFee(double grossAmount, double baseChannelFee, double monthlyVolume) {
        return monthlyVolume >= volumeThreshold ? baseChannelFee * 0.8 : baseChannelFee;
    }

    @Override
    public String getStrategyName() {
        return "MDR berjenjang";
    }
}
