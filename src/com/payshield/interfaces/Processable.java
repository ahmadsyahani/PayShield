package com.payshield.interfaces;

public interface Processable {
    boolean validate(double amount);

    double calculateBaseFee(double amount);
}
