package com.onestopbank.ledger.events;

import java.time.Instant;
import java.util.UUID;

public record TransferPostedEvent(
        String eventId,
        String eventType,
        int eventVersion,
        String correlationId,
        String transactionId,
        String reference,
        String currency,
        long amountMinor,
        String status,
        Instant occurredAt,
        String sourceAccountId,
        String destinationAccountId,
        String sourceCustomerId,
        String destinationCustomerId
) {
    public static TransferPostedEvent create(UUID transactionId, String reference,
            String currency, long amountMinor, UUID sourceAccountId, UUID destinationAccountId,
            String sourceCustomerId, String destinationCustomerId) {
        return new TransferPostedEvent(UUID.randomUUID().toString(),
                "banking.transaction.posted", 2, UUID.randomUUID().toString(),
                transactionId.toString(), reference, currency, amountMinor, "POSTED",
                Instant.now(), sourceAccountId.toString(), destinationAccountId.toString(),
                sourceCustomerId, destinationCustomerId);
    }
}
