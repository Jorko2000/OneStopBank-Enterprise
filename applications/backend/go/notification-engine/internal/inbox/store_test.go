package inbox

import (
	"context"
	"testing"
)

type fakeStore struct{ completed, claimed bool }

func (s *fakeStore) Claim(_ context.Context, _ string) (bool, error) {
	if s.completed || s.claimed {
		return false, nil
	}
	s.claimed = true
	return true, nil
}
func (s *fakeStore) Complete(_ context.Context, _ string) error {
	s.completed = true
	s.claimed = false
	return nil
}
func (s *fakeStore) Release(_ context.Context, _ string) error { s.claimed = false; return nil }
func (s *fakeStore) Close() error                              { return nil }

func TestCompletedEventCannotBeClaimedAgain(t *testing.T) {
	s := &fakeStore{}
	if ok, _ := s.Claim(context.Background(), "evt-1"); !ok {
		t.Fatal("first claim failed")
	}
	if err := s.Complete(context.Background(), "evt-1"); err != nil {
		t.Fatal(err)
	}
	if ok, _ := s.Claim(context.Background(), "evt-1"); ok {
		t.Fatal("completed duplicate claimed")
	}
}
func TestReleasedEventCanBeRetried(t *testing.T) {
	s := &fakeStore{}
	if ok, _ := s.Claim(context.Background(), "evt-2"); !ok {
		t.Fatal("first claim failed")
	}
	_ = s.Release(context.Background(), "evt-2")
	if ok, _ := s.Claim(context.Background(), "evt-2"); !ok {
		t.Fatal("released event should be retryable")
	}
}
