-- V7: Bang log giao dich thanh toan (phuc vu doi soat/debug)

CREATE TABLE IF NOT EXISTS payment_transaction_log (
                                         id                  BIGSERIAL PRIMARY KEY,
                                         payment_id          BIGINT NOT NULL REFERENCES payment (id),
                                         request_payload     TEXT,
                                         response_payload    TEXT,
                                         ipn_payload         TEXT,
                                         created_at          TIMESTAMP NOT NULL DEFAULT now(),
                                         updated_at          TIMESTAMP NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'payment_transaction_log'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_payment_txn_log_payment'
    ) THEN
        EXECUTE 'CREATE INDEX idx_payment_txn_log_payment ON payment_transaction_log (payment_id)';
    END IF;
END
$$;
