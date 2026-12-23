
CREATE TABLE orders (
    id UUID PRIMARY KEY,
    restaurant_id UUID NOT NULL,
    session_id UUID NOT NULL,
    table_id UUID NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',

    subtotal NUMERIC(12, 2) NOT NULL DEFAULT 0.00,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_orders_status
        CHECK (status IN (
            'CREATED',
            'CONFIRMED',
            'IN_PREPARATION',
            'READY',
            'COMPLETED',
            'CANCELLED'
        )),

    CONSTRAINT chk_orders_subtotal
        CHECK (subtotal >= 0)
);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,

    order_id UUID NOT NULL,

    menu_item_id VARCHAR(100) NOT NULL,
    item_name VARCHAR(100) NOT NULL,

    quantity INTEGER NOT NULL,

    unit_price NUMERIC(12, 2) NOT NULL,
    line_total NUMERIC(12, 2) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id)
        REFERENCES orders(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_order_items_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_order_items_unit_price
        CHECK (unit_price > 0),

    CONSTRAINT chk_order_items_line_total
        CHECK (line_total >= 0),

    CONSTRAINT chk_order_items_status
        CHECK (status IN (
            'PENDING',
            'ACCEPTED',
            'PREPARING',
            'READY',
            'SERVED',
            'CANCELLED'
        ))
);

CREATE INDEX idx_orders_session_id
    ON orders(session_id);

CREATE INDEX idx_orders_restaurant_id
    ON orders(restaurant_id);

CREATE INDEX idx_orders_status
    ON orders(status);

CREATE INDEX idx_order_items_order_id
    ON order_items(order_id);

CREATE INDEX idx_order_items_menu_item_id
    ON order_items(menu_item_id);

CREATE INDEX idx_order_items_status
    ON order_items(status);
