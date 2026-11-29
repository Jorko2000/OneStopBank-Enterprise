CREATE TABLE IF NOT EXISTS notification_inbox (
    event_id VARCHAR(200) PRIMARY KEY,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PROCESSING','COMPLETED')),
    claimed_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK ((status='COMPLETED' AND completed_at IS NOT NULL)
        OR (status='PROCESSING' AND completed_at IS NULL))
);
CREATE INDEX IF NOT EXISTS idx_notification_inbox_processing_lease
    ON notification_inbox(claimed_at) WHERE status='PROCESSING';
