package consumer

import (
	"context"
	"encoding/json"
	"fmt"

	"github.com/onestopbank/notification-engine/internal/domain"
	"github.com/onestopbank/notification-engine/internal/inbox"
	"github.com/segmentio/kafka-go"
)

type Consumer struct {
	reader *kafka.Reader
	dlq    *kafka.Writer
	pool   interface {
		Do(context.Context, domain.TransactionEvent) error
	}
	inbox inbox.Store
}

func New(brokers []string, topic, group, dlqTopic string, pool interface {
	Do(context.Context, domain.TransactionEvent) error
}) *Consumer {
	return NewWithInbox(brokers, topic, group, dlqTopic, pool, nil)
}

func NewWithInbox(brokers []string, topic, group, dlqTopic string, pool interface {
	Do(context.Context, domain.TransactionEvent) error
}, inboxStore inbox.Store) *Consumer {
	return &Consumer{
		dlq: &kafka.Writer{
			Addr: kafka.TCP(brokers...), Topic: dlqTopic,
			Balancer: &kafka.Hash{}, RequiredAcks: kafka.RequireAll,
		},
		reader: kafka.NewReader(kafka.ReaderConfig{
			Brokers: brokers, Topic: topic, GroupID: group,
			MinBytes: 1, MaxBytes: 10e6, CommitInterval: 0,
		}),
		pool:  pool,
		inbox: inboxStore,
	}
}

func (c *Consumer) RunOne(ctx context.Context) error {
	msg, err := c.reader.FetchMessage(ctx)
	if err != nil {
		return err
	}

	var event domain.TransactionEvent
	if err := json.Unmarshal(msg.Value, &event); err != nil {
		if dlqErr := c.publishDLQ(ctx, msg, "INVALID_JSON: "+err.Error()); dlqErr != nil {
			return fmt.Errorf("decode failed and DLQ publish failed: %w", dlqErr)
		}
		return c.reader.CommitMessages(ctx, msg)
	}
	if err := event.Validate(); err != nil {
		if dlqErr := c.publishDLQ(ctx, msg, "INVALID_EVENT: "+err.Error()); dlqErr != nil {
			return fmt.Errorf("validation failed and DLQ publish failed: %w", dlqErr)
		}
		return c.reader.CommitMessages(ctx, msg)
	}
	if c.inbox != nil {
		claimed, claimErr := c.inbox.Claim(ctx, event.EventID)
		if claimErr != nil {
			return fmt.Errorf("claim inbox event %s: %w", event.EventID, claimErr)
		}
		if !claimed {
			return c.reader.CommitMessages(ctx, msg)
		}
	}
	if err := c.pool.Do(ctx, event); err != nil {
		if c.inbox != nil {
			if releaseErr := c.inbox.Release(ctx, event.EventID); releaseErr != nil {
				return fmt.Errorf("handler failed (%v) and inbox release failed: %w", err, releaseErr)
			}
		}
		return fmt.Errorf("handle event %s: %w", event.EventID, err)
	}
	if c.inbox != nil {
		if err := c.inbox.Complete(ctx, event.EventID); err != nil {
			return fmt.Errorf("complete inbox event %s: %w", event.EventID, err)
		}
	}
	if err := c.reader.CommitMessages(ctx, msg); err != nil {
		return fmt.Errorf("commit event %s: %w", event.EventID, err)
	}
	return nil
}

func (c *Consumer) publishDLQ(ctx context.Context, msg kafka.Message, reason string) error {
	headers := append([]kafka.Header{}, msg.Headers...)
	headers = append(headers, kafka.Header{Key: "x-onestopbank-dlq-reason", Value: []byte(reason)})
	return c.dlq.WriteMessages(ctx, kafka.Message{
		Key: msg.Key, Value: msg.Value, Headers: headers,
		Time: msg.Time,
	})
}

func (c *Consumer) Close() error {
	readerErr := c.reader.Close()
	writerErr := c.dlq.Close()
	if readerErr != nil {
		return readerErr
	}
	return writerErr
}
