-- V6: Bang Payment

CREATE TABLE IF NOT EXISTS payment (
                         id                  BIGSERIAL PRIMARY KEY,
                         booking_id          BIGINT NOT NULL REFERENCES booking (id),
                         amount              NUMERIC(12, 2) NOT NULL,
                         method              VARCHAR(20) NOT NULL,
                         status              VARCHAR(20) NOT NULL,
                         transaction_ref     VARCHAR(50) NOT NULL UNIQUE,
                         vnp_transaction_no  VARCHAR(50),
                         paid_at             TIMESTAMP,
                         created_at          TIMESTAMP NOT NULL DEFAULT now(),
                         updated_at          TIMESTAMP NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'payment'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_payment_booking'
    ) THEN
        EXECUTE 'CREATE INDEX idx_payment_booking ON payment (booking_id)';
    END IF;
END
$$;
