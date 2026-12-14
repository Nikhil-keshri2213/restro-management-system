CREATE TABLE dining_sessions (
    id UUID PRIMARY KEY,
    table_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    last_activity_at TIMESTAMPTZ NOT NULL,
    order_placed BOOLEAN NOT NULL DEFAULT FALSE,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_dining_sessions_status
        CHECK (status IN ('ACTIVE', 'ABANDONED', 'COMPLETED')),

    CONSTRAINT chk_dining_sessions_closed_at
        CHECK (
            (status = 'ACTIVE' AND closed_at IS NULL)
            OR
            (status IN ('ABANDONED', 'COMPLETED') AND closed_at IS NOT NULL)
        )
);

CREATE INDEX idx_dining_sessions_table_id
    ON dining_sessions (table_id);

CREATE UNIQUE INDEX uk_dining_sessions_one_active_per_table
    ON dining_sessions (table_id)
    WHERE status = 'ACTIVE';