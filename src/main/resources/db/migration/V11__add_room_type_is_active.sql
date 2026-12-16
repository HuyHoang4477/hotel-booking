-- V11:
-- 1) Them co is_active cho room_type de ho tro khoa/ngung ban (hien thi "Het phong") thay vi hard-delete
-- 2) Them cot room_count cho booking de ho tro dat nhieu phong (mac dinh 1, tuong thich du lieu cu)
ALTER TABLE room_type
    ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE booking
    ADD COLUMN IF NOT EXISTS room_count INT NOT NULL DEFAULT 1;
