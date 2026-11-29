package consumer

import (
	"github.com/onestopbank/notification-engine/internal/domain"
	"testing"
)

func TestValidateRequiresStableIdentifiers(t *testing.T) {
	e := domain.TransactionEvent{AmountMinor: 100, Currency: "EUR"}
	if e.Validate() == nil {
		t.Fatal("expected missing identifiers to fail")
	}
}
func TestValidateAcceptsValidEvent(t *testing.T) {
	e := domain.TransactionEvent{EventID: "evt-1", TransactionID: "txn-1", AmountMinor: 100, Currency: "EUR"}
	if err := e.Validate(); err != nil {
		t.Fatal(err)
	}
}
