ALTER TABLE dining_sessions
    ADD COLUMN customer_name VARCHAR(100),
    ADD COLUMN customer_email VARCHAR(150),
    ADD COLUMN number_of_people INTEGER;

-- Existing sessions are retained.
-- New sessions will require all customer details.