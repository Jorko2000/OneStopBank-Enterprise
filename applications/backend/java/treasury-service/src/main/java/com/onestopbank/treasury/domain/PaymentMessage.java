package com.onestopbank.treasury.domain;

import java.time.Instant;
import java.util.UUID;

/** SWIFT-style message envelope. It is a domain representation, not a SWIFT network message. */
public record PaymentMessage(UUID id, UUID instructionId, MessageType messageType,
        String messageReference, String payloadFormat, String payloadHash,
        MessageStatus status, Instant createdAt) {
    public enum MessageType { CUSTOMER_CREDIT_TRANSFER, BANK_TO_BANK_CREDIT_TRANSFER, PAYMENT_STATUS }
    public enum MessageStatus { DRAFT, VALIDATED, QUEUED, SENT, ACKNOWLEDGED, REJECTED, FAILED }
    public PaymentMessage {
        if (id == null || instructionId == null || createdAt == null || messageType == null || status == null)
            throw new IllegalArgumentException("message identity, type, status and timestamp are required");
        require(messageReference, "messageReference"); require(payloadFormat, "payloadFormat"); require(payloadHash, "payloadHash");
        if (!payloadFormat.equals("ISO20022_PACS008") && !payloadFormat.equals("ISO20022_PACS002"))
            throw new IllegalArgumentException("unsupported payload format");
        if (!payloadHash.matches("(?i)[0-9a-f]{64}")) throw new IllegalArgumentException("payloadHash must be SHA-256 hex");
    }
    private static void require(String value, String field) { if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required"); }
}
