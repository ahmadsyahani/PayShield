package com.payshield.payment;

import com.payshield.model.Transaction;

import java.util.Locale;
import java.util.Set;

public final class CardPayment extends PaymentMethod {
    private static final Set<String> NETWORKS = Set.of("VISA", "MASTERCARD", "JCB", "GPN");

    private final String maskedCardNumber;
    private final String cardNetwork;

    public CardPayment(String methodId, String providerName, String maskedCardNumber, String cardNetwork) {
        super(methodId, providerName);
        this.maskedCardNumber = maskedCardNumber == null ? "" : maskedCardNumber.strip();
        this.cardNetwork = cardNetwork == null ? "" : cardNetwork.strip().toUpperCase(Locale.ROOT);
    }

    @Override
    public boolean validate(double amount) {
        return isValidAmount(amount) && NETWORKS.contains(cardNetwork)
                && maskedCardNumber.matches("[0-9*xX -]*[0-9]{4}");
    }

    @Override
    public double calculateBaseFee(double amount) {
        return 0.025 * amount + 2_000;
    }

    @Override
    public String processRefund(Transaction tx) {
        return "Instant Card Chargeback / Reversal ke jaringan " + cardNetwork;
    }

    @Override
    public String getChannelDetails() {
        String lastFour = maskedCardNumber.replaceAll("[^0-9]", "");
        return "Kartu " + cardNetwork + " ****"
                + lastFour.substring(Math.max(0, lastFour.length() - 4));
    }
}
