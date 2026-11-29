package worker

import (
	"context"
	"errors"
	"testing"

	"github.com/onestopbank/notification-engine/internal/domain"
)

func TestDoReturnsHandlerError(t *testing.T) {
	want := errors.New("provider unavailable")
	pool := New(2, 2, func(context.Context, domain.TransactionEvent) error { return want })
	defer pool.Close()
	if err := pool.Do(context.Background(), domain.TransactionEvent{EventID: "evt-1"}); !errors.Is(err, want) {
		t.Fatalf("got %v, want %v", err, want)
	}
}

func TestDoRunsHandler(t *testing.T) {
	called := false
	pool := New(1, 1, func(context.Context, domain.TransactionEvent) error { called = true; return nil })
	defer pool.Close()
	if err := pool.Do(context.Background(), domain.TransactionEvent{}); err != nil {
		t.Fatal(err)
	}
	if !called {
		t.Fatal("handler was not called")
	}
}
