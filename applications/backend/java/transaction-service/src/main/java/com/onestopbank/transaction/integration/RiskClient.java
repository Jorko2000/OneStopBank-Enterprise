package com.onestopbank.transaction.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.*;

@Component
public class RiskClient {
    private final RestClient goClient;
    private final RestClient fraudClient;

    public RiskClient(RestClient.Builder builder,
                      @Value("${services.risk.url:http://localhost:8081}") String riskUrl,
                      @Value("${services.fraud.url:http://localhost:8001}") String fraudUrl) {
        this.goClient = builder.clone().baseUrl(riskUrl).build();
        this.fraudClient = builder.clone().baseUrl(fraudUrl).build();
    }

    public RiskResult evaluate(RiskRequest request) {
        GoRiskResult go = goClient.post().uri("/v1/risk/evaluate").body(request)
                .retrieve().body(GoRiskResult.class);
        if (go == null) throw new IllegalStateException("Go risk engine returned an empty response");

        Map<String,Object> behavioralRequest = new LinkedHashMap<>();
        behavioralRequest.put("transaction_id", request.transactionId());
        behavioralRequest.put("customer_id", request.customerId());
        behavioralRequest.put("amount_minor", request.amountMinor());
        behavioralRequest.put("currency", request.currency());
        behavioralRequest.put("device_id", request.deviceId());
        // Country is intentionally not inferred from the browser; a trusted gateway can add it later.
        JsonNode behavioral = fraudClient.post().uri("/v1/fraud/score")
                .body(behavioralRequest).retrieve().body(JsonNode.class);
        if (behavioral == null || behavioral.path("riskScore").isMissingNode())
            throw new IllegalStateException("Behavioral fraud engine returned an invalid response");

        int behavioralScore = behavioral.path("riskScore").asInt();
        String behavioralDecision = behavioral.path("decision").asText("MANUAL_REVIEW");
        if (behavioralDecision.equals("DUPLICATE_EVENT"))
            throw new IllegalStateException("Behavioral engine reported a duplicate for a new transfer");

        int combinedScore = Math.max(go.riskScore(), behavioralScore);
        String decision = strongest(go.decision(), behavioralDecision);
        List<String> reasons = new ArrayList<>();
        if (go.reasons() != null) reasons.addAll(go.reasons());
        JsonNode reasonNodes = behavioral.path("reasons");
        if (reasonNodes.isArray()) reasonNodes.forEach(n -> {
            String reason = "behavioral:" + n.asText();
            if (!reasons.contains(reason)) reasons.add(reason);
        });
        if (reasons.isEmpty()) reasons.add("risk_engines_returned_no_reason_codes");

        return new RiskResult(request.transactionId(), decision, combinedScore, reasons,
                "go:" + go.modelVersion() + "+python:" + behavioral.path("modelVersion").asText("unknown"),
                "combined-max-severity-v1");
    }

    private String strongest(String a, String b) {
        return rank(a) >= rank(b) ? a : b;
    }
    private int rank(String decision) {
        return switch (decision == null ? "" : decision) {
            case "REJECT", "REJECTED" -> 4;
            case "MANUAL_REVIEW" -> 3;
            case "STEP_UP_AUTH" -> 2;
            case "APPROVE" -> 1;
            default -> 3; // Unknown responses fail closed to manual review.
        };
    }

    public record RiskRequest(String transactionId, String customerId,
                              long amountMinor, String currency, String deviceId) {}
    public record GoRiskResult(String transactionId, String decision,
                               int riskScore, List<String> reasons,
                               String modelVersion, String policyVersion) {}
    public record RiskResult(String transactionId, String decision,
                             int riskScore, List<String> reasons,
                             String modelVersion, String policyVersion) {}
}
