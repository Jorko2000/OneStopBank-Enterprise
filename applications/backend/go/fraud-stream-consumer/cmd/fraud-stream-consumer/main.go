package main

import (
	"context"
	"encoding/json"
	"errors"
	"github.com/onestopbank/fraud-stream-consumer/internal/analytics"
	"log"
	"net/http"
	"os"
	"os/signal"
	"strings"
	"syscall"
	"time"

	"github.com/onestopbank/fraud-stream-consumer/internal/consumer"
	"github.com/segmentio/kafka-go"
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
	analyticsStore, err := analytics.Open(env("FRAUD_ANALYTICS_JOURNAL", "/var/lib/onestopbank-analytics/events.jsonl"))
	if err != nil {
		log.Fatalf("open analytics journal: %v", err)
	}
	graphStore, err := analytics.OpenGraph(env("TRANSACTION_GRAPH_JOURNAL", "/var/lib/onestopbank-analytics/transactions.jsonl"))
	if err != nil {
		log.Fatalf("open transaction graph journal: %v", err)
	}
	mux := http.NewServeMux()
	mux.HandleFunc("/health", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		_, _ = w.Write([]byte(`{"status":"UP"}`))
	})
	mux.HandleFunc("/v1/analytics/graph", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		w.Header().Set("Content-Type", "application/json")
		_ = json.NewEncoder(w).Encode(graphStore.Snapshot())
	})
	mux.HandleFunc("/v1/analytics/risk", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		w.Header().Set("Content-Type", "application/json")
		_ = json.NewEncoder(w).Encode(analyticsStore.Snapshot())
	})
	allowedOrigins := map[string]bool{}
	for _, origin := range strings.Split(env("ANALYTICS_ALLOWED_ORIGINS", "http://localhost:4200,http://127.0.0.1:4200"), ",") {
		if trimmed := strings.TrimSpace(origin); trimmed != "" {
			allowedOrigins[trimmed] = true
		}
	}
	handler := http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("X-Content-Type-Options", "nosniff")
		w.Header().Set("Cache-Control", "no-store")
		w.Header().Set("Referrer-Policy", "no-referrer")
		w.Header().Set("X-Frame-Options", "DENY")
		origin := r.Header.Get("Origin")
		if origin != "" && allowedOrigins[origin] {
			w.Header().Set("Access-Control-Allow-Origin", origin)
			w.Header().Set("Vary", "Origin")
			w.Header().Set("Access-Control-Allow-Methods", "GET, OPTIONS")
			w.Header().Set("Access-Control-Allow-Headers", "Authorization, Content-Type")
		}
		if r.Method == http.MethodOptions {
			if origin == "" || !allowedOrigins[origin] {
				http.Error(w, "origin not allowed", http.StatusForbidden)
				return
			}
			w.WriteHeader(http.StatusNoContent)
			return
		}
		mux.ServeHTTP(w, r)
	})
	server := &http.Server{
		Addr: env("ANALYTICS_HTTP_ADDR", ":8090"), Handler: handler,
		ReadHeaderTimeout: 5 * time.Second, ReadTimeout: 15 * time.Second,
		WriteTimeout: 30 * time.Second, IdleTimeout: 60 * time.Second,
		MaxHeaderBytes: 1 << 20,
	}
	go func() {
		if err := server.ListenAndServe(); err != nil && err != http.ErrServerClosed {
			log.Printf("analytics HTTP server: %v", err)
		}
	}()
	defer func() {
		shutdownCtx, cancel := context.WithTimeout(context.Background(), 10*time.Second)
		defer cancel()
		if err := server.Shutdown(shutdownCtx); err != nil {
			log.Printf("analytics HTTP shutdown: %v", err)
		}
	}()
	transactionReader := kafka.NewReader(kafka.ReaderConfig{
		Brokers: brokers, Topic: env("TRANSACTION_EVENTS_TOPIC", "banking.transaction.events"),
		GroupID:  env("TRANSACTION_GRAPH_GROUP_ID", "onestopbank-transaction-graph"),
		MinBytes: 1, MaxBytes: 10e6, MaxWait: time.Second, CommitInterval: 0,
	})
	defer transactionReader.Close()
	go func() {
		for {
			message, fetchErr := transactionReader.FetchMessage(ctx)
			if fetchErr != nil {
				if errors.Is(fetchErr, context.Canceled) {
					return
				}
				log.Printf("transaction graph fetch failed: %v", fetchErr)
				time.Sleep(time.Second)
				continue
			}
			var event analytics.TransactionEvent
			if err := json.Unmarshal(message.Value, &event); err != nil || event.EventType != "banking.transaction.posted" {
				log.Printf("transaction graph event ignored: invalid or unsupported payload")
				if commitErr := transactionReader.CommitMessages(ctx, message); commitErr != nil {
					log.Printf("ignored event commit failed: %v", commitErr)
				}
				continue
			}
			if err := graphStore.Record(event); err != nil {
				log.Printf("transaction graph persistence failed; source offset retained: %v", err)
				time.Sleep(time.Second)
				continue
			}
			if err := transactionReader.CommitMessages(ctx, message); err != nil {
				log.Printf("transaction graph commit failed: %v", err)
			}
		}
	}()
	reader := kafka.NewReader(kafka.ReaderConfig{
		Brokers: brokers, Topic: env("KAFKA_TOPIC", "banking.fraud.risk-decisions"),
		GroupID:  env("KAFKA_GROUP_ID", "onestopbank-fraud-analytics"),
		MinBytes: 1, MaxBytes: 10e6, MaxWait: time.Second,
		CommitInterval: 0,
	})
	defer reader.Close()
	dlqTopic := env("KAFKA_DLQ_TOPIC", "banking.fraud.risk-decisions.dlq")
	dlqWriter := &kafka.Writer{
		Addr: kafka.TCP(brokers...), Topic: dlqTopic,
		Balancer: &kafka.Hash{}, RequiredAcks: kafka.RequireAll,
	}
	defer dlqWriter.Close()
	log.Printf("fraud stream consumer started: topic=%s", env("KAFKA_TOPIC", "banking.fraud.risk-decisions"))

	for {
		message, err := reader.FetchMessage(ctx)
		if err != nil {
			if errors.Is(err, context.Canceled) {
				return
			}
			log.Printf("fetch failed: %v", err)
			time.Sleep(time.Second)
			continue
		}
		event, err := consumer.Decode(message.Value)
		if err != nil {
			dlqMessage := kafka.Message{
				Key: message.Key, Value: message.Value,
				Headers: append(message.Headers,
					kafka.Header{Key: "x-onestopbank-dlq-reason", Value: []byte(err.Error())},
					kafka.Header{Key: "x-onestopbank-source-topic", Value: []byte(message.Topic)}),
				Time: time.Now(),
			}
			if publishErr := dlqWriter.WriteMessages(ctx, dlqMessage); publishErr != nil {
				log.Printf("DLQ publish failed; source offset retained: error=%v", publishErr)
				time.Sleep(time.Second)
				continue
			}
			if commitErr := reader.CommitMessages(ctx, message); commitErr != nil {
				log.Printf("DLQ published but source commit failed; duplicate DLQ delivery possible: %v", commitErr)
			}
			continue
		}
		if err := analyticsStore.Record(event); err != nil {
			log.Printf("analytics persistence failed; source offset retained: event_id=%s error=%v", event.EventID, err)
			time.Sleep(time.Second)
			continue
		}
		log.Printf("risk event consumed: event_id=%s transaction_id=%s decision=%s score=%d reasons=%s policy=%s",
			event.EventID, event.TransactionID, event.Decision, event.RiskScore,
			strings.Join(event.Reasons, ","), event.PolicyVersion)
		if err := reader.CommitMessages(ctx, message); err != nil {
			log.Printf("commit failed; event may be replayed: event_id=%s error=%v", event.EventID, err)
		}
	}
}
