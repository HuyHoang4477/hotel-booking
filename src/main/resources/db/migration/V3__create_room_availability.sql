-- V3: Bang Availability Matrix

CREATE TABLE IF NOT EXISTS room_availability (
                                   id              BIGSERIAL PRIMARY KEY,
                                   room_type_id    BIGINT NOT NULL REFERENCES room_type (id),
                                   date            DATE NOT NULL,
                                   total_count     INT NOT NULL,
                                   available_count INT NOT NULL,
                                   created_at      TIMESTAMP NOT NULL DEFAULT now(),
                                   updated_at      TIMESTAMP NOT NULL DEFAULT now(),
                                   CONSTRAINT uq_room_availability UNIQUE (room_type_id, date),
                                   CONSTRAINT chk_available_range CHECK (available_count >= 0 AND available_count <= total_count)
);

-- Index phuc vu truy van tim kiem theo date range cho 1 room_type
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'room_availability'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_room_availability_room_type_date'
    ) THEN
        EXECUTE 'CREATE INDEX idx_room_availability_room_type_date ON room_availability (room_type_id, date)';
    END IF;
END
$$;
