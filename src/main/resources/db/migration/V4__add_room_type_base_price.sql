-- V4: Them cot gia co ban cho RoomType (placeholder don gian de Booking tinh duoc totalPrice)
-- Dynamic Pricing Engine day du (theo ngay thuong/cuoi tuan/le, phu thu khach, giam gia luy tien)
-- se duoc trien khai o buoc rieng, luc do se doc them bang pricing_rule thay vi dung thang cot nay.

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
          AND column_name = 'base_price_per_night'
    ) THEN
        EXECUTE 'ALTER TABLE room_type ADD COLUMN base_price_per_night NUMERIC(12, 2) NOT NULL DEFAULT 0';
    END IF;
END
$$;
