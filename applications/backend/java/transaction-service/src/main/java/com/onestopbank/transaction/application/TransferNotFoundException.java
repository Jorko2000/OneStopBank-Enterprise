package com.onestopbank.transaction.application;

public class TransferNotFoundException extends RuntimeException {
    public TransferNotFoundException(String message) { super(message); }
}
