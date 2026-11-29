package main

import (
	"context"
	"log"
	"os"
	"os/signal"
	"strings"
	"syscall"
	"time"

	"github.com/onestopbank/notification-engine/internal/consumer"
	"github.com/onestopbank/notification-engine/internal/domain"
	"github.com/onestopbank/notification-engine/internal/inbox"
	"github.com/onestopbank/notification-engine/internal/worker"
)

func env(key, fallback string) string {
	if value := os.Getenv(key); value != "" {
		return value
	}
	return fallback
}

func main() {
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	brokers := strings.Split(env("KAFKA_BROKERS", "localhost:9092"), ",")
	topic := env("KAFKA_TOPIC", "banking.transaction.events")
	dlqTopic := env("KAFKA_DLQ_TOPIC", "banking.transaction.events.dlq")
	group := env("KAFKA_GROUP_ID", "onestopbank-notifications")

	pool := worker.New(4, 32, func(ctx context.Context, event domain.TransactionEvent) error {
		// Replace this adapter with an email/SMS/push provider. Keep provider calls
		// idempotent using event.EventID as the provider idempotency key.
		log.Printf("notification queued: event_id=%s transaction_id=%s status=%s amount_minor=%d %s",
			event.EventID, event.TransactionID, event.Status, event.AmountMinor, event.Currency)
		return nil
	})
	defer pool.Close()

	var c *consumer.Consumer
	inboxDSN := os.Getenv("INBOX_DATABASE_URL")
	if inboxDSN != "" {
		store, err := inbox.OpenPostgres(ctx, inboxDSN, 5*time.Minute)
		if err != nil {
			log.Fatalf("open durable inbox: %v", err)
		}
		defer store.Close()
		c = consumer.NewWithInbox(brokers, topic, group, dlqTopic, pool, store)
		log.Printf("durable inbox enabled")
	} else {
		log.Printf("WARNING: durable inbox disabled; duplicate notification side effects are possible")
		c = consumer.New(brokers, topic, group, dlqTopic, pool)
	}
	defer c.Close()

	log.Printf("notification engine listening: topic=%s dlq=%s group=%s", topic, dlqTopic, group)
	for {
		if err := c.RunOne(ctx); err != nil {
			if ctx.Err() != nil {
				return
			}
			log.Printf("consumer error (will retry): %v", err)
			select {
			case <-ctx.Done():
				return
			case <-time.After(2 * time.Second):
			}
		}
	}
}
