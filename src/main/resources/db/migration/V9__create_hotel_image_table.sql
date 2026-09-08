-- V9: Bang Hotel Image va cot Image Url cho Room Type

CREATE TABLE IF NOT EXISTS hotel_image (
    id              BIGSERIAL PRIMARY KEY,
    hotel_id        BIGINT NOT NULL REFERENCES hotel (id) ON DELETE CASCADE,
    image_url       TEXT NOT NULL,
    caption         VARCHAR(255),
    is_primary      BOOLEAN NOT NULL DEFAULT FALSE,
    display_order   INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'hotel_image'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_hotel_image_hotel'
    ) THEN
        EXECUTE 'CREATE INDEX idx_hotel_image_hotel ON hotel_image (hotel_id)';
    END IF;
END
$$;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'room_type'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'room_type'
          AND column_name = 'image_url'
    ) THEN
        EXECUTE 'ALTER TABLE room_type ADD COLUMN image_url TEXT';
    END IF;
END
$$;
