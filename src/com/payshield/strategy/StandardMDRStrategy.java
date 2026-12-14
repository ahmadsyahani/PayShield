package com.payshield.strategy;

import com.payshield.interfaces.FeeStrategy;

public final class StandardMDRStrategy implements FeeStrategy {
    @Override
    public double calculateMerchantFee(double grossAmount, double baseChannelFee, double monthlyVolume) {
        return baseChannelFee;
    }

    @Override
    public String getStrategyName() {
        return "Standard MDR";
    }
}
