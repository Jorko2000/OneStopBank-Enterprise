package domain

import "errors"

type TransactionEvent struct {
	EventID       string `json:"eventId"`
	EventType     string `json:"eventType"`
	EventVersion  int    `json:"eventVersion"`
	CorrelationID string `json:"correlationId"`
	TransactionID string `json:"transactionId"`
	Currency      string `json:"currency"`
	AmountMinor   int64  `json:"amountMinor"`
	Status        string `json:"status"`
	OccurredAt    string `json:"occurredAt"`
}

func (e TransactionEvent) Validate() error {
	if e.EventID == "" || e.TransactionID == "" {
		return errors.New("eventId and transactionId are required")
	}
	if e.AmountMinor <= 0 {
		return errors.New("amountMinor must be positive")
	}
	if e.Currency == "" {
		return errors.New("currency is required")
	}
	return nil
}
