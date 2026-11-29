package risk

import (
	"errors"
	"strings"
)

type EvaluationRequest struct {
	TransactionID       string `json:"transactionId"`
	CustomerID          string `json:"customerId"`
	AmountMinor         int64  `json:"amountMinor"`
	Currency            string `json:"currency"`
	DeviceID            string `json:"deviceId,omitempty"`
	DeviceKnown         bool   `json:"deviceKnown,omitempty"`
	SessionAgeMinutes  int    `json:"sessionAgeMinutes,omitempty"`
	TransactionsLastHour int   `json:"transactionsLastHour,omitempty"`
	FailedAttemptsLastHour int `json:"failedAttemptsLastHour,omitempty"`
	CountryChanged      bool   `json:"countryChanged,omitempty"`
}

type EvaluationResult struct {
	TransactionID string   `json:"transactionId"`
	Decision      string   `json:"decision"`
	RiskScore     int      `json:"riskScore"`
	Reasons       []string `json:"reasons"`
	ModelVersion  string   `json:"modelVersion"`
	PolicyVersion string   `json:"policyVersion"`
}

// Evaluate is a deterministic, explainable policy baseline. Client-provided signals
// are advisory only; production velocity/device signals must be server-observed.
func Evaluate(in EvaluationRequest) (EvaluationResult, error) {
	if strings.TrimSpace(in.TransactionID) == "" || strings.TrimSpace(in.CustomerID) == "" {
		return EvaluationResult{}, errors.New("transactionId and customerId are required")
	}
	if in.AmountMinor <= 0 { return EvaluationResult{}, errors.New("amountMinor must be positive") }
	if len(in.Currency) != 3 { return EvaluationResult{}, errors.New("currency must be a three-letter code") }
	if in.SessionAgeMinutes < 0 || in.TransactionsLastHour < 0 || in.FailedAttemptsLastHour < 0 {
		return EvaluationResult{}, errors.New("risk signal counts and session age cannot be negative")
	}

	score := 5
	reasons := []string{"baseline_rules_passed"}
	add := func(points int, reason string) { score += points; reasons = append(reasons, reason) }
	if in.AmountMinor >= 1_000_000 { add(35, "large_amount_review") }
	if !strings.EqualFold(in.Currency, "EUR") { add(10, "non_eur_currency") }
	if in.DeviceID != "" && !in.DeviceKnown { add(20, "new_device") }
	if in.SessionAgeMinutes > 0 && in.SessionAgeMinutes < 5 { add(15, "recent_session") }
	if in.TransactionsLastHour >= 5 { add(20, "high_transaction_velocity") }
	if in.FailedAttemptsLastHour >= 3 { add(25, "repeated_failed_attempts") }
	if in.CountryChanged { add(20, "country_change") }
	if score > 100 { score = 100 }

	decision := "APPROVE"
	if score >= 70 { decision = "MANUAL_REVIEW" } else if score >= 40 { decision = "STEP_UP_AUTH" }
	return EvaluationResult{
		TransactionID: in.TransactionID, Decision: decision, RiskScore: score,
		Reasons: reasons, ModelVersion: "rules-baseline-v2", PolicyVersion: "retail-transfer-2026-01",
	}, nil
}
