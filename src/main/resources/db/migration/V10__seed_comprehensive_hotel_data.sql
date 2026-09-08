-- V10: Seed Comprehensive Hotels, Images, RoomTypes, Amenities, Rooms and Availability

-- 1. Seed Amenities
INSERT INTO amenity (name, icon) VALUES
    ('Wi-Fi Tốc độ cao', 'wifi'),
    ('Hồ bơi vô cực', 'pool'),
    ('Spa & Massage trị liệu', 'spa'),
    ('Buffet sáng cao cấp', 'utensils'),
    ('Phòng Gym & Yoga', 'dumbbell'),
    ('Bãi biển riêng', 'umbrella-beach'),
    ('Đưa đón sân bay', 'car'),
    ('Bar & Lounge tầng thượng', 'cocktail'),
    ('Dịch vụ phòng 24/7', 'bell'),
    ('Bãi đỗ xe miễn phí', 'square-parking')
ON CONFLICT (name) DO UPDATE SET icon = EXCLUDED.icon;

-- 2. Seed Hotels
INSERT INTO hotel (id, name, address, phone, is_active) VALUES
    (1, 'Vinpearl Resort & Spa Da Nang', '23 Truong Sa, Ngu Hanh Son, Da Nang', '0236 3968 888', true),
    (2, 'JW Marriott Phu Quoc Emerald Bay Resort', 'Bai Khem, An Thoi, Phu Quoc, Kien Giang', '0297 3779 999', true),
    (3, 'Capella Hanoi', '11 Le Phung Hieu, Hoan Kiem, Ha Noi', '024 3987 8888', true),
    (4, 'The Reverie Saigon', '22-36 Nguyen Hue, Ben Nghe, Quan 1, TP. Ho Chi Minh', '028 3823 6688', true),
    (5, 'Hotel de la Coupole - MGallery Sa Pa', '01 Hoang Lien, Sa Pa, Lao Cai', '0214 3629 999', true),
    (6, 'Amiana Resort Nha Trang', 'Pham Van Dong, Vinh Hoa, Nha Trang, Khanh Hoa', '0258 3556 888', true),
    (7, 'Dalat Palace Heritage Hotel', '02 Tran Phu, Phuong 3, Da Lat, Lam Dong', '0263 3825 444', true),
    (8, 'Pullman Vung Tau Resort', '15 Thi Sach, Thang Tam, Vung Tau, Ba Ria - Vung Tau', '0254 3551 777', true)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    address = EXCLUDED.address,
    phone = EXCLUDED.phone,
    is_active = EXCLUDED.is_active;

SELECT setval('hotel_id_seq', (SELECT MAX(id) FROM hotel));

-- 3. Seed Hotel Images (Multiple HD images per hotel)
DELETE FROM hotel_image WHERE hotel_id IN (1, 2, 3, 4, 5, 6, 7, 8);

INSERT INTO hotel_image (hotel_id, image_url, caption, is_primary, display_order) VALUES
    -- Vinpearl Danang (Hotel 1)
    (1, 'https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1600&q=80', 'Toàn cảnh Resort & Hồ bơi ven biển', true, 1),
    (1, 'https://images.unsplash.com/photo-1582719508461-905c673771fd?auto=format&fit=crop&w=1600&q=80', 'Sảnh lễ tân sang trọng đẳng cấp', false, 2),
    (1, 'https://images.unsplash.com/photo-1571003123894-1f0594d2b5d9?auto=format&fit=crop&w=1600&q=80', 'Hồ bơi vô cực view biển Non Nước', false, 3),
    (1, 'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1600&q=80', 'Nhà hàng ẩm thực Á - Âu 5 sao', false, 4),
    (1, 'https://images.unsplash.com/photo-1540555700478-4be289fbecef?auto=format&fit=crop&w=1600&q=80', 'Akoya Spa trên mặt hồ thanh tịnh', false, 5),

    -- JW Marriott Phu Quoc (Hotel 2)
    (2, 'https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?auto=format&fit=crop&w=1600&q=80', 'Kiến trúc đại học Lamarck độc đáo', true, 1),
    (2, 'https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?auto=format&fit=crop&w=1600&q=80', 'Khuôn viên resort ngập tràn sắc hoa', false, 2),
    (2, 'https://images.unsplash.com/photo-1571896349842-33c89424de2d?auto=format&fit=crop&w=1600&q=80', 'Hồ bơi vỏ sò Seashell Pool biểu tượng', false, 3),
    (2, 'https://images.unsplash.com/photo-1550966871-3ed3cdb5ed0c?auto=format&fit=crop&w=1600&q=80', 'Nhà hàng Pink Pearl ẩm thực Pháp', false, 4),
    (2, 'https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=1600&q=80', 'Bãi Khem cát trắng mịn như kem', false, 5),

    -- Capella Hanoi (Hotel 3)
    (3, 'https://images.unsplash.com/photo-1564501049412-61c2a3083791?auto=format&fit=crop&w=1600&q=80', 'Mặt tiền khách sạn phong cách Art Deco', true, 1),
    (3, 'https://images.unsplash.com/photo-1590381105924-c72589b9ef3f?auto=format&fit=crop&w=1600&q=80', 'Sảnh vinh danh nghệ thuật Opera', false, 2),
    (3, 'https://images.unsplash.com/photo-1544025162-d76694265947?auto=format&fit=crop&w=1600&q=80', 'Nhà hàng Teppanyaki Koki Michelin 1 sao', false, 3),
    (3, 'https://images.unsplash.com/photo-1544161515-4ab6ce6db874?auto=format&fit=crop&w=1600&q=80', 'Hồ bơi ngầm La Grotta và Auriga Spa', false, 4),
    (3, 'https://images.unsplash.com/photo-1572177812156-58036aae439c?auto=format&fit=crop&w=1600&q=80', 'Diva''s Lounge - Cocktail nghệ thuật', false, 5),

    -- The Reverie Saigon (Hotel 4)
    (4, 'https://images.unsplash.com/photo-1551882547-ff40c63fe5fa?auto=format&fit=crop&w=1600&q=80', 'Tòa nhà Times Square hoa lệ trung tâm Quận 1', true, 1),
    (4, 'https://images.unsplash.com/photo-1587985064135-0366536eab42?auto=format&fit=crop&w=1600&q=80', 'Nội thất hoàng gia Ý tráng lệ', false, 2),
    (4, 'https://images.unsplash.com/photo-1576013551627-0cc20b96c2a7?auto=format&fit=crop&w=1600&q=80', 'Hồ bơi vô cực ngắm trọn phố đi bộ Nguyễn Huệ', false, 3),
    (4, 'https://images.unsplash.com/photo-1555396273-367ea4eb4db5?auto=format&fit=crop&w=1600&q=80', 'Nhà hàng ẩm thực Cafe Cardinal', false, 4),

    -- Hotel de la Coupole Sa Pa (Hotel 5)
    (5, 'https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1600&q=80', 'Lâu đài Pháp kiêu sa giữa mây trời Sa Pa', true, 1),
    (5, 'https://images.unsplash.com/photo-1576013551627-0cc20b96c2a7?auto=format&fit=crop&w=1600&q=80', 'Hồ bơi nước nóng trong nhà Le Grand Bassin', false, 2),
    (5, 'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1600&q=80', 'Nhà hàng Chic phong cách thời trang haute couture', false, 3),
    (5, 'https://images.unsplash.com/photo-1514933651103-005eec06c04b?auto=format&fit=crop&w=1600&q=80', 'Absinthe Bar & Lounge sân thượng ngắm đỉnh Fansipan', false, 4),

    -- Amiana Resort Nha Trang (Hotel 6)
    (6, 'https://images.unsplash.com/photo-1540541338287-41700207dee6?auto=format&fit=crop&w=1600&q=80', 'Ốc đảo nhiệt đới thanh bình bên vịnh Nha Trang', true, 1),
    (6, 'https://images.unsplash.com/photo-1571003123894-1f0594d2b5d9?auto=format&fit=crop&w=1600&q=80', 'Hồ bơi nước biển tự nhiên 2.500m2', false, 2),
    (6, 'https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=1600&q=80', 'Bờ biển riêng cát trắng êm đềm', false, 3),
    (6, 'https://images.unsplash.com/photo-1540555700478-4be289fbecef?auto=format&fit=crop&w=1600&q=80', 'Tắm bùn khoáng nóng riêng tư tại Amiana Spa', false, 4),

    -- Dalat Palace Heritage Hotel (Hotel 7)
    (7, 'https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1600&q=80', 'Khách sạn di sản cổ kính bên hồ Xuân Hương', true, 1),
    (7, 'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1600&q=80', 'Đồi thông thơ mộng và sân golf 18 lỗ', false, 2),
    (7, 'https://images.unsplash.com/photo-1550966871-3ed3cdb5ed0c?auto=format&fit=crop&w=1600&q=80', 'Nhà hàng Le Rabelais lãng mạn phong cách cổ điển', false, 3),

    -- Pullman Vung Tau (Hotel 8)
    (8, 'https://images.unsplash.com/photo-1582719508461-905c673771fd?auto=format&fit=crop&w=1600&q=80', 'Kiến trúc vòm atrium ấn tượng bậc nhất Vũng Tàu', true, 1),
    (8, 'https://images.unsplash.com/photo-1576013551627-0cc20b96c2a7?auto=format&fit=crop&w=1600&q=80', 'Hồ bơi ngoài trời kết hợp quầy bar hiện đại', false, 2),
    (8, 'https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1600&q=80', 'Nhà hàng Riviera buffet hải sản tươi sống', false, 3);

-- 4. Seed Room Types
INSERT INTO room_type (id, hotel_id, name, description, standard_occupancy, max_occupancy, base_price_per_night, image_url) VALUES
    -- Vinpearl Danang (Hotel 1)
    (1, 1, 'Deluxe Ocean View', 'Phòng rộng 48m2 với ban công nhìn thẳng ra biển Non Nước, trang bị giường King sang trọng và bồn tắm cẩm thạch.', 2, 3, 2450000.00, 'https://images.unsplash.com/photo-1618773928121-c32242e63f39?auto=format&fit=crop&w=1200&q=80'),
    (2, 1, 'Executive Suite Panorama', 'Căn hộ khách sạn 85m2 có phòng khách riêng, view toàn cảnh biển và núi Ngũ Hành Sơn.', 2, 4, 4200000.00, 'https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1200&q=80'),
    (3, 1, '3-Bedroom Ocean Villa', 'Biệt thự 3 phòng ngủ 320m2 có hồ bơi riêng biệt lập, phòng khách lớn và lối đi thẳng ra bãi biển.', 6, 8, 11500000.00, 'https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=1200&q=80'),

    -- JW Marriott Phu Quoc (Hotel 2)
    (4, 2, 'Emerald Bay View Room', 'Thiết kế theo khoa học cổ điển, ban công ngắm trọn vịnh Ngọc Bích với bồn tắm tự do.', 2, 3, 5800000.00, 'https://images.unsplash.com/photo-1591088398332-8a7791972843?auto=format&fit=crop&w=1200&q=80'),
    (5, 2, 'Rue de Lamarck Suite', 'Suite cao cấp phong cách đại học cổ thế kỷ 19, không gian 110m2 đầy tính nghệ thuật.', 2, 4, 9200000.00, 'https://images.unsplash.com/photo-1566665797739-1674de7a421a?auto=format&fit=crop&w=1200&q=80'),
    (6, 2, 'Turquoise Ocean Front Villa', 'Biệt thự mặt biển có hồ bơi vô cực riêng, quản gia riêng 24/7.', 4, 6, 19800000.00, 'https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1200&q=80'),

    -- Capella Hanoi (Hotel 3)
    (7, 3, 'Premier Room Opera', 'Phòng nghệ thuật lấy cảm hứng từ các vở kịch opera kinh điển, view phố cổ Hà Nội yên bình.', 2, 2, 6500000.00, 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1200&q=80'),
    (8, 3, 'Grand Opera Suite', 'Suite hoàng gia với sân hiên riêng ngắm trọn Nhà hát Lớn Hà Nội, quầy bar cao cấp tại phòng.', 2, 4, 14000000.00, 'https://images.unsplash.com/photo-1595526114035-0d45ed16cfbf?auto=format&fit=crop&w=1200&q=80'),

    -- The Reverie Saigon (Hotel 4)
    (9, 4, 'Deluxe King Room', 'Nội thất nhập khẩu từ Ý, cửa kính chạm trần ngắm sông Sài Gòn và thành phố hoa lệ.', 2, 3, 5200000.00, 'https://images.unsplash.com/photo-1598928506311-c55ded91a20c?auto=format&fit=crop&w=1200&q=80'),
    (10, 4, 'Panorama Suite', 'Tầm nhìn 270 độ bao trọn trung tâm Sài Gòn, bồn tắm sục jacuzzi view trời đêm lộng lẫy.', 2, 4, 10500000.00, 'https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=1200&q=80'),

    -- Hotel de la Coupole Sa Pa (Hotel 5)
    (11, 5, 'Classic Mountain View', 'Ban công nhìn ra thung lũng Mường Hoa, sắc màu rực rỡ hòa quyện nét dân tộc Tây Bắc.', 2, 3, 3100000.00, 'https://images.unsplash.com/photo-1618773928121-c32242e63f39?auto=format&fit=crop&w=1200&q=80'),
    (12, 5, 'Executive Suite Fansipan', 'Phòng khách sang trọng trên tầng cao nhất, ngắm nhìn đỉnh Fansipan hùng vĩ giữa biển mây.', 2, 4, 5900000.00, 'https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1200&q=80'),

    -- Amiana Resort Nha Trang (Hotel 6)
    (13, 6, 'Deluxe Villa Garden View', 'Nằm ẩn mình giữa vườn nhiệt đới xanh mát, bồn tắm ngoài trời chạm khắc từ đá nguyên khối.', 2, 3, 2900000.00, 'https://images.unsplash.com/photo-1566665797739-1674de7a421a?auto=format&fit=crop&w=1200&q=80'),
    (14, 6, 'Ocean Pool Villa', 'Biệt thự sát biển với hồ bơi tràn bờ riêng tư, ngắm hoàng hôn vịnh Nha Trang.', 4, 6, 8800000.00, 'https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=1200&q=80'),

    -- Dalat Palace Heritage Hotel (Hotel 7)
    (15, 7, 'Heritage Superior Room', 'Không gian kiến trúc Pháp thuộc cổ kính, lò sưởi ấm cúng và sàn gỗ tự nhiên thơm ngát.', 2, 3, 2200000.00, 'https://images.unsplash.com/photo-1595526114035-0d45ed16cfbf?auto=format&fit=crop&w=1200&q=80'),
    (16, 7, 'Heritage Suite Xuan Huong', 'Suite cổ điển view trọn hồ Xuân Hương mộng mơ, phòng khách phong cách quý tộc.', 2, 4, 4600000.00, 'https://images.unsplash.com/photo-1578683010236-d716f9a3f461?auto=format&fit=crop&w=1200&q=80'),

    -- Pullman Vung Tau (Hotel 8)
    (17, 8, 'Superior King Ocean View', 'Phòng nghỉ hiện đại với giường Pullman Sweet Bed đặc trưng, ban công ngắm Bãi Sau.', 2, 3, 2100000.00, 'https://images.unsplash.com/photo-1618773928121-c32242e63f39?auto=format&fit=crop&w=1200&q=80'),
    (18, 8, 'Executive Suite Bãi Sau', 'Không gian 75m2 với đặc quyền vào Executive Lounge, trà chiều và cocktail tối miễn phí.', 2, 4, 3800000.00, 'https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=1200&q=80')
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    standard_occupancy = EXCLUDED.standard_occupancy,
    max_occupancy = EXCLUDED.max_occupancy,
    base_price_per_night = EXCLUDED.base_price_per_night,
    image_url = EXCLUDED.image_url;

SELECT setval('room_type_id_seq', (SELECT MAX(id) FROM room_type));

-- 5. Seed Rooms (Mỗi RoomType có 5-10 phòng)
DO $$
DECLARE
    rt_id BIGINT;
    r_num INT;
BEGIN
    FOR rt_id IN 1..18 LOOP
        FOR r_num IN 101..106 LOOP
            INSERT INTO room (room_type_id, room_number, floor, status)
            VALUES (rt_id, (rt_id * 1000 + r_num)::varchar, (r_num / 100), 'AVAILABLE')
            ON CONFLICT (room_type_id, room_number) DO NOTHING;
        END LOOP;
    END LOOP;
END
$$;

-- 6. Seed Room Availability Matrix cho 90 ngày tới
DO $$
DECLARE
    rt_id BIGINT;
    cur_date DATE;
    total_r INT;
BEGIN
    FOR rt_id IN 1..18 LOOP
        SELECT count(*) INTO total_r FROM room WHERE room_type_id = rt_id;
        IF total_r > 0 THEN
            INSERT INTO room_availability (room_type_id, date, total_count, available_count)
            SELECT
                rt_id,
                d::date,
                total_r,
                total_r
            FROM generate_series(CURRENT_DATE, CURRENT_DATE + INTERVAL '90 days', INTERVAL '1 day') AS d
            ON CONFLICT (room_type_id, date) DO UPDATE
            SET total_count = EXCLUDED.total_count,
                available_count = EXCLUDED.available_count;
        END IF;
    END LOOP;
END
$$;
