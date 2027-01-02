
CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    bill_id UUID NOT NULL,
    bill_number VARCHAR(50) NOT NULL,
    customer_name VARCHAR(100) NOT NULL,
    customer_email VARCHAR(150) NOT NULL,
    notification_type VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT uk_notification_event_id UNIQUE (event_id)
);

CREATE INDEX idx_notification_status_created_at
    ON notifications(status, created_at);

CREATE INDEX idx_notification_bill_id
    ON notifications(bill_id);
