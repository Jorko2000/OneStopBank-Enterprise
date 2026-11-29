package com.onestopbank.ledger.domain;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException() {
        super("Insufficient available funds");
    }
}
