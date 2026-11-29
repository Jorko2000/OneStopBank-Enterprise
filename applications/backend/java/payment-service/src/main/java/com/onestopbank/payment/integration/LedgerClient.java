package com.onestopbank.payment.integration;

import com.onestopbank.payment.domain.CardPayment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.Map;
import java.util.UUID;

@Component
public class LedgerClient {
    private final RestClient client;
    private final UUID merchantSettlementAccountId;

    public LedgerClient(
            RestClient.Builder builder,
            @Value("${app.ledger.base-url:http://localhost:8083}") String baseUrl,
            @Value("${app.ledger.merchant-settlement-account-id:}") String settlementAccountId) {
        this.client=builder.baseUrl(baseUrl).build();
        this.merchantSettlementAccountId=settlementAccountId.isBlank()?null:UUID.fromString(settlementAccountId);
    }

    public void postCapture(CardPayment payment, long amountMinor, String bearerToken) {
        if (merchantSettlementAccountId == null) {
            throw new IllegalStateException("Merchant settlement account is not configured");
        }
        Map<String,Object> request=Map.of(
            "sourceAccountId", payment.getAccountId(),
            "destinationAccountId", merchantSettlementAccountId,
            "amountMinor", amountMinor,
            "currency", payment.getCurrency(),
            "reference", "CARD_CAPTURE:" + payment.getId()
        );
        client.post().uri("/api/v1/transfers")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
            .header("Idempotency-Key", "card-payment-" + payment.getId() + "-capture")
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .toBodilessEntity();
    }
    public void postRefund(CardPayment payment, long amountMinor, long cumulativeRefundedMinor, String bearerToken) {
        if (merchantSettlementAccountId == null) {
            throw new IllegalStateException("Merchant settlement account is not configured");
        }
        Map<String,Object> request=Map.of(
            "sourceAccountId", merchantSettlementAccountId,
            "destinationAccountId", payment.getAccountId(),
            "amountMinor", amountMinor,
            "currency", payment.getCurrency(),
            "reference", "CARD_REFUND:" + payment.getId()
        );
        client.post().uri("/api/v1/transfers")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
            .header("Idempotency-Key", "card-payment-" + payment.getId() + "-refund-" + cumulativeRefundedMinor)
            .contentType(MediaType.APPLICATION_JSON)
            .body(request).retrieve().toBodilessEntity();
    }

}
