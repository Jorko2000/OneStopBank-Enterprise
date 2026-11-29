package analytics

import (
	"github.com/onestopbank/fraud-stream-consumer/internal/consumer"
	"path/filepath"
	"testing"
	"time"
)

func TestRecordIsIdempotentAndPersists(t *testing.T) {
	path := filepath.Join(t.TempDir(), "events.jsonl")
	s, err := Open(path)
	if err != nil {
		t.Fatal(err)
	}
	e := consumer.RiskDecisionEvent{EventID: "e1", TransactionID: "tx1", Decision: "MANUAL_REVIEW", RiskScore: 85, OccurredAt: time.Now().UTC()}
	if err = s.Record(e); err != nil {
		t.Fatal(err)
	}
	if err = s.Record(e); err != nil {
		t.Fatal(err)
	}
	snap := s.Snapshot()
	if snap.Events != 1 || snap.HighRiskEvents != 1 || snap.Decisions["MANUAL_REVIEW"] != 1 {
		t.Fatalf("unexpected snapshot: %+v", snap)
	}
	reopened, err := Open(path)
	if err != nil {
		t.Fatal(err)
	}
	if reopened.Snapshot().Events != 1 {
		t.Fatal("journal did not survive restart")
	}
}
