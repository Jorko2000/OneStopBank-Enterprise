package consumer

import (
	"encoding/json"
	"errors"
	"strings"
	"time"
)

type RiskDecisionEvent struct {
	EventID       string    `json:"eventId"`
	TransactionID string    `json:"transactionId"`
	Decision      string    `json:"decision"`
	RiskScore     int       `json:"riskScore"`
	Reasons       []string  `json:"reasons"`
	ModelVersion  string    `json:"modelVersion"`
	PolicyVersion string    `json:"policyVersion"`
	OccurredAt    time.Time `json:"occurredAt"`
}

func Decode(payload []byte) (RiskDecisionEvent, error) {
	var event RiskDecisionEvent
	if err := json.Unmarshal(payload, &event); err != nil {
		return event, err
	}
	if strings.TrimSpace(event.EventID) == "" || strings.TrimSpace(event.TransactionID) == "" {
		return event, errors.New("eventId and transactionId are required")
	}
	switch event.Decision {
	case "APPROVE", "STEP_UP_AUTH", "MANUAL_REVIEW", "REJECT", "REJECTED":
	default:
		return event, errors.New("unsupported risk decision")
	}
	if event.RiskScore < 0 || event.RiskScore > 100 {
		return event, errors.New("riskScore must be between 0 and 100")
	}
	if strings.TrimSpace(event.ModelVersion) == "" {
		return event, errors.New("modelVersion is required")
	}
	return event, nil
}
