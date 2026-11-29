package inbox

import (
	"context"
	"database/sql"
	"errors"
	"time"

	_ "github.com/jackc/pgx/v5/stdlib"
)

type Store interface {
	Claim(context.Context, string) (bool, error)
	Complete(context.Context, string) error
	Release(context.Context, string) error
	Close() error
}

type PostgresStore struct {
	db    *sql.DB
	lease time.Duration
}

func OpenPostgres(ctx context.Context, dsn string, lease time.Duration) (*PostgresStore, error) {
	if dsn == "" {
		return nil, errors.New("inbox database URL is required")
	}
	if lease <= 0 {
		lease = 5 * time.Minute
	}
	db, err := sql.Open("pgx", dsn)
	if err != nil {
		return nil, err
	}
	db.SetMaxOpenConns(10)
	db.SetMaxIdleConns(5)
	db.SetConnMaxLifetime(30 * time.Minute)
	if err := db.PingContext(ctx); err != nil {
		_ = db.Close()
		return nil, err
	}
	return &PostgresStore{db: db, lease: lease}, nil
}

func (s *PostgresStore) Claim(ctx context.Context, eventID string) (bool, error) {
	result, err := s.db.ExecContext(ctx, `
        INSERT INTO notification_inbox(event_id, status, claimed_at, updated_at)
        VALUES ($1, 'PROCESSING', now(), now())
        ON CONFLICT (event_id) DO UPDATE
          SET status = 'PROCESSING', claimed_at = now(), updated_at = now()
          WHERE notification_inbox.status <> 'COMPLETED'
            AND notification_inbox.claimed_at < now() - ($2 * interval '1 second')
    `, eventID, int64(s.lease.Seconds()))
	if err != nil {
		return false, err
	}
	rows, err := result.RowsAffected()
	return rows == 1, err
}

func (s *PostgresStore) Complete(ctx context.Context, eventID string) error {
	result, err := s.db.ExecContext(ctx, `
        UPDATE notification_inbox
           SET status='COMPLETED', completed_at=now(), updated_at=now()
         WHERE event_id=$1 AND status='PROCESSING'
    `, eventID)
	if err != nil {
		return err
	}
	rows, err := result.RowsAffected()
	if err != nil {
		return err
	}
	if rows != 1 {
		return errors.New("inbox claim not found or no longer owned")
	}
	return nil
}

func (s *PostgresStore) Release(ctx context.Context, eventID string) error {
	_, err := s.db.ExecContext(ctx, `DELETE FROM notification_inbox WHERE event_id=$1 AND status='PROCESSING'`, eventID)
	return err
}

func (s *PostgresStore) Close() error { return s.db.Close() }
