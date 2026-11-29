package risk

import "testing"

func TestEvaluateRejectsNonPositiveAmount(t *testing.T) {
	_, err := Evaluate(EvaluationRequest{TransactionID:"tx-1", CustomerID:"customer-1", AmountMinor:0, Currency:"EUR"})
	if err == nil { t.Fatal("expected validation error") }
}

func TestEvaluateLargeAmountRequiresStepUp(t *testing.T) {
	got, err := Evaluate(EvaluationRequest{TransactionID:"tx-2", CustomerID:"customer-1", AmountMinor:1_000_000, Currency:"EUR"})
	if err != nil { t.Fatal(err) }
	if got.Decision != "STEP_UP_AUTH" { t.Fatalf("decision = %q, want STEP_UP_AUTH", got.Decision) }
}

func TestEvaluateCombinesVelocityAndDeviceSignals(t *testing.T) {
	got, err := Evaluate(EvaluationRequest{
		TransactionID:"tx-3", CustomerID:"customer-1", AmountMinor:2500, Currency:"EUR",
		DeviceID:"device-hash", DeviceKnown:false, TransactionsLastHour:7,
		FailedAttemptsLastHour:4, CountryChanged:true,
	})
	if err != nil { t.Fatal(err) }
	if got.Decision != "MANUAL_REVIEW" { t.Fatalf("decision = %q, want MANUAL_REVIEW", got.Decision) }
	if len(got.Reasons) < 4 { t.Fatalf("expected explainability reasons, got %v", got.Reasons) }
}

func TestEvaluateRejectsNegativeSignals(t *testing.T) {
	_, err := Evaluate(EvaluationRequest{TransactionID:"tx-4", CustomerID:"c", AmountMinor:10, Currency:"EUR", TransactionsLastHour:-1})
	if err == nil { t.Fatal("expected negative signal validation error") }
}
