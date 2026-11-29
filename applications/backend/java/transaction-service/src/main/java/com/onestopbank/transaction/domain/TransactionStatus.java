package com.onestopbank.transaction.domain;

public enum TransactionStatus {
    RECEIVED, VALIDATING, RISK_REVIEW, MANUAL_REVIEW,
    APPROVED, POSTED, COMPLETED, REJECTED, FAILED
}
