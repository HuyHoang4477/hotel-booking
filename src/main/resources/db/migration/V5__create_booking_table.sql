-- V5: Bang Booking

CREATE TABLE IF NOT EXISTS booking (
                         id                      BIGSERIAL PRIMARY KEY,
                         code                    VARCHAR(20) NOT NULL UNIQUE,
                         user_id                 BIGINT NOT NULL REFERENCES app_user (id),
                         room_type_id            BIGINT NOT NULL REFERENCES room_type (id),
                         check_in                DATE NOT NULL,
                         check_out               DATE NOT NULL,
                         guest_count             INT NOT NULL,
                         total_price             NUMERIC(12, 2) NOT NULL,
                         status                  VARCHAR(20) NOT NULL,
                         hold_expires_at         TIMESTAMP,
                         created_by_staff_id     BIGINT REFERENCES app_user (id),
                         created_at              TIMESTAMP NOT NULL DEFAULT now(),
                         updated_at              TIMESTAMP NOT NULL DEFAULT now(),
                         CONSTRAINT chk_booking_dates CHECK (check_out > check_in)
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'booking'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_booking_user'
    ) THEN
        EXECUTE 'CREATE INDEX idx_booking_user ON booking (user_id)';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'booking'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_booking_room_type'
    ) THEN
        EXECUTE 'CREATE INDEX idx_booking_room_type ON booking (room_type_id)';
    END IF;
END
$$;
-- Phuc vu BookingExpirationScheduler quet booking PENDING_PAYMENT qua han
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'booking'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_booking_status_hold_expires'
    ) THEN
        EXECUTE 'CREATE INDEX idx_booking_status_hold_expires ON booking (status, hold_expires_at)';
    END IF;
END
$$;
 
