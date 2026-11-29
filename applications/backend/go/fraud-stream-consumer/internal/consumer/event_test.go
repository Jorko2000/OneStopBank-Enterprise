package consumer

import "testing"

func TestDecodeValidRiskDecision(t *testing.T) {
	payload := []byte(`{"eventId":"evt-1","transactionId":"tx-1","decision":"MANUAL_REVIEW","riskScore":85,"reasons":["new_device"],"modelVersion":"rules-v2","policyVersion":"policy-1","occurredAt":"2026-11-29T10:00:00Z"}`)
	got, err := Decode(payload)
	if err != nil {
		t.Fatal(err)
	}
	if got.RiskScore != 85 || got.Decision != "MANUAL_REVIEW" {
		t.Fatalf("unexpected event: %+v", got)
	}
}

func TestDecodeRejectsInvalidScore(t *testing.T) {
	payload := []byte(`{"eventId":"evt-1","transactionId":"tx-1","decision":"APPROVE","riskScore":101,"modelVersion":"rules-v2"}`)
	if _, err := Decode(payload); err == nil {
		t.Fatal("expected score validation error")
	}
}

func TestDecodeRejectsUnknownDecision(t *testing.T) {
	payload := []byte(`{"eventId":"evt-1","transactionId":"tx-1","decision":"MAYBE","riskScore":10,"modelVersion":"rules-v2"}`)
	if _, err := Decode(payload); err == nil {
		t.Fatal("expected decision validation error")
	}
}
