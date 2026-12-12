CREATE TABLE restaurant_tables (
    id UUID PRIMARY KEY,
    restaurant_id UUID NOT NULL,
    table_number VARCHAR(20) NOT NULL,
    capacity SMALLINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uk_restaurant_table_number
        UNIQUE (restaurant_id, table_number)
);

CREATE INDEX idx_restaurant_tables_restaurant_id
    ON restaurant_tables (restaurant_id);