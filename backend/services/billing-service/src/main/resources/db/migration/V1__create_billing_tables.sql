
-- ==========================================
-- RESTRO BILLING SERVICE
-- V1: Create Billing Database Tables
-- ==========================================

-- 1. Bills
CREATE TABLE bills (
    id UUID PRIMARY KEY,
    bill_number VARCHAR(50) NOT NULL UNIQUE,

    restaurant_id UUID NOT NULL,
    session_id UUID NOT NULL UNIQUE,

    subtotal NUMERIC(12, 2) NOT NULL,
    tax_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    grand_total NUMERIC(12, 2) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'GENERATED',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_bill_subtotal CHECK (subtotal >= 0),
    CONSTRAINT chk_bill_tax CHECK (tax_amount >= 0),
    CONSTRAINT chk_bill_discount CHECK (discount_amount >= 0),
    CONSTRAINT chk_bill_total CHECK (grand_total >= 0),
    CONSTRAINT chk_bill_status CHECK (
        status IN ('GENERATED', 'PARTIALLY_PAID', 'PAID', 'CANCELLED')
    )
);

-- 2. Bill Items
CREATE TABLE bill_items (
    id UUID PRIMARY KEY,
    bill_id UUID NOT NULL,
    order_id UUID NOT NULL,

    menu_item_id VARCHAR(100) NOT NULL,
    item_name VARCHAR(255) NOT NULL,

    quantity INTEGER NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    line_total NUMERIC(12, 2) NOT NULL,

    CONSTRAINT fk_bill_items_bill
        FOREIGN KEY (bill_id) REFERENCES bills(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_bill_item_quantity CHECK (quantity > 0),
    CONSTRAINT chk_bill_item_price CHECK (unit_price >= 0),
    CONSTRAINT chk_bill_item_total CHECK (line_total >= 0)
);

-- 3. Payments
CREATE TABLE payments (
    id UUID PRIMARY KEY,
    bill_id UUID NOT NULL,

    amount NUMERIC(12, 2) NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    transaction_reference VARCHAR(150),
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payments_bill
        FOREIGN KEY (bill_id) REFERENCES bills(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_payment_amount CHECK (amount > 0),

    CONSTRAINT chk_payment_method CHECK (
        payment_method IN ('CASH', 'UPI', 'CARD')
    ),

    CONSTRAINT chk_payment_status CHECK (
        payment_status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED')
    )
);

-- 4. Indexes
CREATE INDEX idx_bills_restaurant_id
    ON bills(restaurant_id);

CREATE INDEX idx_bills_status
    ON bills(status);

CREATE INDEX idx_bill_items_bill_id
    ON bill_items(bill_id);

CREATE INDEX idx_bill_items_order_id
    ON bill_items(order_id);

CREATE INDEX idx_payments_bill_id
    ON payments(bill_id);

CREATE INDEX idx_payments_status
    ON payments(payment_status);
