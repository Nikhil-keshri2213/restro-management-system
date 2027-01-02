ALTER TABLE bills
    ADD COLUMN customer_name VARCHAR(100),
    ADD COLUMN customer_email VARCHAR(150);

CREATE INDEX idx_bills_customer_email
    ON bills(customer_email);