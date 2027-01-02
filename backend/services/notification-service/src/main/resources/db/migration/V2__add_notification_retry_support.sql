ALTER TABLE notifications
ADD COLUMN event_payload TEXT;

ALTER TABLE notifications
ADD COLUMN next_attempt_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_notification_retry
ON notifications(status, next_attempt_at);