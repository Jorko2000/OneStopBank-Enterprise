package analytics

import (
	"path/filepath"
	"testing"
	"time"
)

func TestGraphStoreDetectsRepeatedEdgesAndThreeAccountCycle(t *testing.T) {
	g, err := OpenGraph(filepath.Join(t.TempDir(), "graph.jsonl"))
	if err != nil {
		t.Fatal(err)
	}
	events := []TransactionEvent{
		{EventID: "1", EventType: "banking.transaction.posted", TransactionID: "t1", SourceAccountID: "A", DestinationAccountID: "B", AmountMinor: 100, Currency: "EUR", OccurredAt: time.Now()},
		{EventID: "2", EventType: "banking.transaction.posted", TransactionID: "t2", SourceAccountID: "A", DestinationAccountID: "B", AmountMinor: 200, Currency: "EUR", OccurredAt: time.Now()},
		{EventID: "3", EventType: "banking.transaction.posted", TransactionID: "t3", SourceAccountID: "B", DestinationAccountID: "C", AmountMinor: 300, Currency: "EUR", OccurredAt: time.Now()},
		{EventID: "4", EventType: "banking.transaction.posted", TransactionID: "t4", SourceAccountID: "C", DestinationAccountID: "A", AmountMinor: 400, Currency: "EUR", OccurredAt: time.Now()},
	}
	for _, e := range events {
		if err := g.Record(e); err != nil {
			t.Fatal(err)
		}
	}
	if err := g.Record(events[0]); err != nil {
		t.Fatal(err)
	}
	snap := g.Snapshot()
	if snap.Transactions != 4 || snap.UniqueAccounts != 3 || len(snap.RepeatedCounterparties) != 1 || len(snap.CircularPatterns) != 1 || len(snap.RiskFindings) < 2 {
		t.Fatalf("unexpected graph: %+v", snap)
	}
	if snap.CircularPatterns[0].TotalAmountMinor != 1000 || snap.CircularPatterns[0].Currency != "EUR" {
		t.Fatalf("wrong cycle aggregate: %+v", snap.CircularPatterns[0])
	}
	foundCycle := false
	for _, f := range snap.RiskFindings {
		if f.Pattern == "THREE_ACCOUNT_CIRCULAR_FLOW" && f.RiskScore == 65 && f.Severity == "MEDIUM" {
			foundCycle = true
		}
	}
	if !foundCycle {
		t.Fatalf("expected explainable circular-flow finding: %+v", snap.RiskFindings)
	}
	reopened, err := OpenGraph(g.path)
	if err != nil {
		t.Fatal(err)
	}
	if reopened.Snapshot().Transactions != 4 {
		t.Fatal("graph journal did not persist")
	}
}
func TestGraphRejectsInvalidTransfer(t *testing.T) {
	g, err := OpenGraph(filepath.Join(t.TempDir(), "graph.jsonl"))
	if err != nil {
		t.Fatal(err)
	}
	if err := g.Record(TransactionEvent{EventID: "bad", SourceAccountID: "A", DestinationAccountID: "A", AmountMinor: 1, Currency: "EUR"}); err == nil {
		t.Fatal("expected invalid transfer rejection")
	}
}
