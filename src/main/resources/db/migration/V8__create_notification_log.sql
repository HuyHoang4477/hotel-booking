-- V8: Bang lich su gui thong bao (email/Zalo)

CREATE TABLE IF NOT EXISTS notification_log (
                                  id          BIGSERIAL PRIMARY KEY,
                                  user_id     BIGINT NOT NULL REFERENCES app_user (id),
                                  booking_id  BIGINT REFERENCES booking (id),
                                  channel     VARCHAR(20) NOT NULL,
                                  type        VARCHAR(30) NOT NULL,
                                  content     TEXT,
                                  status      VARCHAR(20) NOT NULL,
                                  created_at  TIMESTAMP NOT NULL DEFAULT now(),
                                  updated_at  TIMESTAMP NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'notification_log'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_notification_log_user'
    ) THEN
        EXECUTE 'CREATE INDEX idx_notification_log_user ON notification_log (user_id)';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'notification_log'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_notification_log_booking'
    ) THEN
        EXECUTE 'CREATE INDEX idx_notification_log_booking ON notification_log (booking_id)';
    END IF;
END
$$;
