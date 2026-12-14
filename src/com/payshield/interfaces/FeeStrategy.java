package com.payshield.interfaces;

public interface FeeStrategy {
    double calculateMerchantFee(double grossAmount, double baseChannelFee, double monthlyVolume);

    String getStrategyName();
}
