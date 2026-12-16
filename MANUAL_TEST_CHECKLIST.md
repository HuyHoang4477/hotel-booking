# MANUAL_TEST_CHECKLIST.md — Hướng dẫn Manual Test Toàn bộ Hệ thống Hotel Booking

Tài liệu hướng dẫn kiểm thử thủ công **từng bước cụ thể** cho toàn bộ chức năng, luồng nghiệp vụ, tính năng mới (`V11`, đặt nhiều phòng, khóa khách sạn, đóng bán hạng phòng hiển thị **Hết phòng**, auto-refresh token...) và bảo mật của hệ thống **LuxStay (Hotel Booking System)**.

> **Cách dùng:** Thực hiện tuần tự từ **Phần 0 → Phần 6** và đánh dấu `[x]` vào từng test case sau khi kiểm tra đạt. Nếu phát hiện lỗi, ghi lại bước tái hiện, HTTP status và ảnh chụp DevTools (Console/Network) ở bảng cuối tài liệu.

---

## Phần 0: Chuẩn bị Môi trường & Dữ liệu Test

### 0.1. Cấu hình `.env` và khởi động hệ thống
- [ ] **TC-001 — Tạo file `.env`:**
  - **Bước làm:** Sao chép `.env.example` thành `.env` ở thư mục gốc `d:\hotel-booking`, điền đầy đủ:
    - `DB_HOST=localhost`, `DB_PORT=5432`, `DB_NAME=hotel_booking`, `DB_USERNAME=root`, `DB_PASSWORD=...`
    - `REDIS_HOST=localhost`, `REDIS_PORT=6379`
    - `JWT_SECRET` (chuỗi ngẫu nhiên ≥ 32 ký tự, **không** bắt đầu bằng `change-this-secret`)
    - `GMAIL_USERNAME` & `GMAIL_APP_PASSWORD` (App Password 16 ký tự từ Google Account)
    - `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, `VNPAY_RETURN_URL=http://localhost:3000/payment/vnpay-return`
    - `COOKIE_SECURE=false` (khi test local HTTP; chỉ đặt `true` khi triển khai HTTPS production)
- [ ] **TC-002 — Khởi chạy đầy đủ dịch vụ:**
  - **Cách 1 (Docker Compose — giống production):**
    ```powershell
    docker compose up -d --build
    ```
  - **Cách 2 (Dev trực tiếp — dễ xem log hot-reload):**
    - Terminal 1: `docker compose up -d --wait postgres redis` rồi `mvn spring-boot:run`
    - Terminal 2: `cd hotel-booking-frontend` rồi `npm run dev`
  - **Kết quả mong đợi:**
    - Log Spring Boot báo Flyway áp dụng thành công tới **`V11__add_room_type_is_active.sql`** (`ddl-auto: validate` pass, không báo cảnh báo dùng `JWT_SECRET` mặc định).
    - Mở `http://localhost:8080/api/hotels` → trả JSON gồm **8 khách sạn mẫu** (`id` 1→8), tất cả `active: true`.
    - Mở `http://localhost:3000` → trang chủ LuxStay tải sạch, không lỗi Console.

### 0.2. Chuẩn bị 5 tài khoản kiểm thử (phủ đủ vai trò & biên quyền)
> Flyway (`V1`–`V11`) chỉ seed **8 khách sạn, 18 hạng phòng (108 phòng vật lý), tồn kho 90 ngày tới** — **không** seed sẵn user. Hãy chuẩn bị các tài khoản sau:

| Mã test | Email gợi ý | Vai trò | Phạm vi | Cách tạo |
| --- | --- | --- | --- | --- |
| **GUEST A** | `guest1@example.com` (dùng email thật nhận được OTP) | `ROLE_GUEST` | Khách chính | Đăng ký tại `/register` → verify OTP tại `/verify-otp` |
| **GUEST B** | `guest2@example.com` | `ROLE_GUEST` | Khách phụ (test phân quyền & tranh chấp) | Đăng ký tại `/register` → verify OTP |
| **GUEST U** | `unverified@example.com` | `ROLE_GUEST` (`UNVERIFIED`) | Test chưa verify & badge `UNVERIFIED` | Đăng ký tại `/register`, **KHÔNG** nhập OTP |
| **ADMIN** | `admin@example.com` | `ROLE_ADMIN` | Toàn hệ thống | Đăng ký + verify OTP, sau đó chạy lệnh SQL bên dưới |
| **STAFF 1** | `staff1@example.com` | `ROLE_STAFF` | Gán **Hotel #1** (Vinpearl Da Nang) | Đăng nhập `ADMIN` → `/admin/users` → **+ Tạo nhân viên** |
| **STAFF 0** | `staff0@example.com` | `ROLE_STAFF` | Chưa gán khách sạn | Tạo như `STAFF 1`, sau đó chọn `— Chưa gán —` ở `/admin/users` |

- [ ] **TC-003 — Nâng quyền tài khoản `ADMIN` trên PostgreSQL:**
  ```powershell
  docker exec -it hotel-postgres psql -U root -d hotel_booking -c "UPDATE app_user SET role_id = (SELECT id FROM role WHERE name = 'ROLE_ADMIN'), status = 'ACTIVE' WHERE email = 'admin@example.com';"
  ```
  *(Thay `root` / `hotel_booking` đúng với `.env` của bạn.)*
  - **Kết quả mong đợi:** `UPDATE 1`. Đăng nhập `admin@example.com` thấy menu **Quản trị (`/admin`)** và **Nhân viên (`/staff`)** trên Navbar.

---

## Phần 1: Khu vực Công khai (Không cần đăng nhập)

### 1.1. Trang chủ (`/`), Danh sách (`/hotels`) & Chi tiết khách sạn (`/hotels/[id]`)
- [ ] **TC-101 — Trang chủ (`/`):**
  - **Bước làm:** Mở `http://localhost:3000`.
  - **Kết quả mong đợi:** Hiển thị Hero banner, thanh tìm kiếm (`SearchForm`) có sẵn ngày mặc định là **ngày mai → ngày kia** theo giờ địa phương (kể cả khi test lúc 00:00–06:59 sáng giờ VN), 4 điểm đến nổi bật, nút **Xem tất cả khách sạn**.
- [ ] **TC-102 — Danh sách khách sạn (`/hotels`):**
  - **Bước làm:** Bấm **Khách sạn** trên Navbar → `/hotels`.
  - **Kết quả mong đợi:** Hiển thị đủ **8 khách sạn mẫu** (Vinpearl Da Nang, JW Marriott Phu Quoc, Capella Hanoi, The Reverie Saigon, Hotel de la Coupole Sa Pa, Amiana Nha Trang, Dalat Palace, Pullman Vung Tau) kèm ảnh bìa, số lượng ảnh, địa chỉ, SĐT.
- [ ] **TC-103 — Chi tiết khách sạn & Lightbox ảnh (`/hotels/1`):**
  - **Bước làm:** Bấm vào **Vinpearl Resort & Spa Da Nang** → `/hotels/1`. Bấm vào ảnh chính hoặc nút **Xem tất cả 5 ảnh**, bấm mũi tên **Trước / Tiếp**, bấm nền tối hoặc nút **X** để đóng.
  - **Kết quả mong đợi:** Lightbox chuyển ảnh mượt; danh sách hạng phòng hiển thị đủ 3 hạng (`Deluxe Ocean View` 2.450.000 ₫, `Executive Suite Panorama` 4.200.000 ₫, `3-Bedroom Ocean Villa` 11.500.000 ₫).
- [ ] **TC-104 — Nút "Chọn phòng này" trên `/hotels/1`:**
  - **Bước làm:** Bấm **Chọn phòng này** ở `Deluxe Ocean View`.
  - **Kết quả mong đợi:** Chuyển sang `/search?hotelId=1&checkIn=...&checkOut=...&guests=2&rooms=1` với ngày hợp lệ (không rỗng) và tự động tải kết quả phòng của Hotel #1.

### 1.2. Tìm kiếm phòng trống (`/search`) & Edge cases của `SearchForm`
- [ ] **TC-105 — Tìm kiếm cơ bản (1 phòng, 2 đêm):**
  - **Bước làm:** Mở `/search`, chọn `checkIn` = ngày mai, `checkOut` = +3 ngày (2 đêm), `Số khách` = `2`, `Số phòng` = `1` → bấm **Tìm phòng**.
  - **Kết quả mong đợi:** Hiển thị các hạng phòng còn trống kèm `6 phòng` (dữ liệu seed mới), `2 đêm`, tổng cộng = `giá/đêm × 2` (ví dụ `Deluxe Ocean View`: `4.900.000 ₫`).
- [ ] **TC-106 — Tìm kiếm nhiều phòng (`rooms > 1`) & truyền đúng `guestCount`:**
  - **Bước làm:** Tìm `checkIn` = ngày mai, `checkOut` = +3 ngày (2 đêm), `Số khách` = `3`, `Số phòng` = `2` → bấm **Tìm phòng**.
  - **Kết quả mong đợi:**
    - Tổng tiền trên card hiển thị `Tổng cộng (2 đêm × 2 phòng)` = `giá/đêm × 2 × 2` (ví dụ `Deluxe Ocean View`: `9.800.000 ₫`).
    - Nhìn URL nút **Đặt ngay** (hoặc bấm vào khi đã đăng nhập): chứa đúng `guestCount=3&roomCount=2` (không bị ép về `standardOccupancy=2` hay `roomCount=1`).
- [ ] **TC-107 — Lọc theo sức chứa khách (`maxOccupancy × rooms`):**
  - **Bước làm:** Đặt `Số khách` = `7`, `Số phòng` = `1` → bấm **Tìm phòng**.
  - **Kết quả mong đợi:** Chỉ hiển thị các hạng phòng có `maxOccupancy >= 7` (ví dụ `3-Bedroom Ocean Villa` sức chứa 6–8 khách).
- [ ] **TC-108 — Xóa trắng ô ngày trên `SearchForm` không bị crash:**
  - **Bước làm:** Trong ô input `Nhận phòng`, bấm nút **Clear / Xóa** (hoặc nhấn Backspace xóa ngày).
  - **Kết quả mong đợi:** Giao diện **không** bị crash trắng màn hình (`RangeError: Invalid time value`). Khi chọn lại ngày nhận phòng lớn hơn hoặc bằng ngày trả phòng, ngày trả phòng tự nhảy sang ngày kế tiếp.
- [ ] **TC-109 — Chọn đặt phòng khi chưa đăng nhập:**
  - **Bước làm:** Ở trạng thái chưa đăng nhập, bấm **Đặt ngay** trên 1 phòng bất kỳ.
  - **Kết quả mong đợi:** Middleware tự chuyển hướng sang `/login?redirectTo=%2Fbook%3FroomTypeId%3D...`.

---

## Phần 2: Xác thực, OTP, Phiên đăng nhập & Hồ sơ Tài khoản

### 2.1. Đăng ký (`/register`) & Xác thực OTP (`/verify-otp`)
- [ ] **TC-201 — Đăng ký tài khoản mới hợp lệ:**
  - **Bước làm:** Mở `/register`, nhập Họ tên, Email (nhận được mail thật), Mật khẩu (≥ 8 ký tự), SĐT (`0901234567`) → bấm **Đăng ký**.
  - **Kết quả mong đợi:** Chuyển sang `/verify-otp?email=...`; hộp thư nhận được email HTML từ LuxStay chứa mã OTP 6 chữ số (hiệu lực 5 phút).
- [ ] **TC-202 — Validation số điện thoại & trùng email:**
  - **Bước làm:** Thử đăng ký với SĐT sai (`123` hoặc `abc123456`) → báo lỗi `400` validation. Thử đăng ký lại bằng email đã `ACTIVE` → báo lỗi email đã tồn tại (`409`). Thử đăng ký lại bằng email `GUEST U` đang `UNVERIFIED` → cho phép cập nhật và gửi OTP mới.
- [ ] **TC-203 — Chặn đăng nhập trước khi verify OTP:**
  - **Bước làm:** Mở `/login`, nhập email & mật khẩu của `GUEST U` (chưa verify).
  - **Kết quả mong đợi:** Từ chối đăng nhập, hiển thị thông báo tài khoản chưa được xác thực.
- [ ] **TC-204 — Kiểm thử OTP (sai mã, cooldown 60s, giới hạn 5 lần sai, xác thực đúng):**
  - **Bước làm trên `/verify-otp?email=...`:**
    1. Nhập sai OTP (`000000`) → bấm **Xác nhận** → báo lỗi OTP không đúng kèm số lần thử còn lại.
    2. Bấm **Gửi lại mã OTP** ngay khi vừa đăng ký (< 60s) → hiển thị thông báo lỗi cooldown rõ ràng (không im lặng).
    3. Chờ hết 60s, bấm **Gửi lại mã OTP** → hiện thông báo thành công, nút đếm ngược `Gửi lại sau 60s`, email mới được gửi.
    4. *(Tùy chọn)* Nhập sai liên tiếp **5 lần** → báo vượt quá số lần thử tối đa, mã OTP cũ bị hủy trên Redis, phải gửi lại mã mới.
    5. Dán (Ctrl+V) hoặc nhập đúng 6 chữ số OTP mới nhất → hiện thông báo xác thực thành công và chuyển về `/login`.

### 2.2. Đăng nhập (`/login`), HttpOnly Cookie, Auto Refresh Token & Đăng xuất
- [ ] **TC-205 — Đăng nhập sai & hiện/ẩn mật khẩu:**
  - **Bước làm:** Nhập sai mật khẩu hoặc email không tồn tại → báo lỗi chung `"Email hoặc mật khẩu không đúng"`. Bấm icon con mắt → mật khẩu ẩn/hiện bình thường.
- [ ] **TC-206 — Đăng nhập thành công & kiểm tra bảo mật phiên:**
  - **Bước làm:** Đăng nhập bằng `GUEST A` (từ URL có `?redirectTo=/book?...`). Mở **DevTools → Application**:
  - **Kết quả mong đợi:**
    - Tự quay lại đúng trang `/book?...`.
    - Mục **Cookies** có `hbs_access_token` và `hbs_refresh_token` với cờ **`HttpOnly = ✓`** (và chạy bình thường trên `http://localhost:3000` khi `COOKIE_SECURE=false`).
    - Mục **Local Storage** và **Session Storage** **KHÔNG** chứa bất kỳ JWT nào.
- [ ] **TC-207 — Kiểm tra tự động làm mới phiên (Auto Refresh Token):**
  - **Bước làm:** Khi đang đăng nhập `GUEST A`, mở **DevTools → Application → Cookies**, xóa riêng cookie **`hbs_access_token`** (giữ nguyên **`hbs_refresh_token`**), sau đó tải lại trang (`F5`) hoặc mở `/account/bookings` và `/account/profile`.
  - **Kết quả mong đợi:** Người dùng **KHÔNG** bị đá ra `/login`; trang vẫn tải bình thường và kiểm tra lại Cookies thấy `hbs_access_token` đã được cấp mới tự động!
- [ ] **TC-208 — Đăng xuất:**
  - **Bước làm:** Bấm avatar góc phải Navbar → chọn **Đăng xuất**.
  - **Kết quả mong đợi:** Cả 2 cookie `hbs_access_token` và `hbs_refresh_token` bị xóa; mở lại `/account/profile` bị đẩy về `/login`.

### 2.3. Quên mật khẩu & Đặt lại mật khẩu (`/forgot-password`)
- [ ] **TC-209 — Chống dò email (Email Enumeration):**
  - **Bước làm:** Từ `/login` bấm **Quên mật khẩu?** → nhập email không tồn tại (`nobody999@example.com`) → bấm gửi.
  - **Kết quả mong đợi:** Vẫn hiện thông báo trung tính và chuyển sang Bước 2 (không tiết lộ email có tồn tại hay không), không gửi email.
- [ ] **TC-210 — Đặt lại mật khẩu thành công:**
  - **Bước làm:**
    1. Quay lại Bước 1, nhập email `GUEST A` → nhận email *"Yêu cầu đặt lại mật khẩu tài khoản"* chứa OTP 6 số.
    2. Ở Bước 2, thử nhập Mật khẩu mới và Xác nhận mật khẩu **khác nhau** → báo lỗi khớp mật khẩu, không gửi request.
    3. Thử nhập sai OTP → báo lỗi.
    4. Nhập đúng OTP + mật khẩu mới (≥ 8 ký tự) → báo thành công và chuyển về `/login`.
    5. Đăng nhập bằng mật khẩu **cũ** → thất bại; đăng nhập bằng mật khẩu **mới** → thành công.

### 2.4. Hồ sơ cá nhân & Đổi mật khẩu (`/account/profile`)
- [ ] **TC-211 — Xem & cập nhật hồ sơ:**
  - **Bước làm:** Đăng nhập `GUEST A` → mở `/account/profile`. Kiểm tra ô Email bị khóa (disabled), hiển thị đúng vai trò **Khách hàng** và badge **Đang hoạt động**. Đổi Họ tên + SĐT (`0909888777`) → bấm **Lưu thay đổi** → `F5` tải lại trang.
  - **Kết quả mong đợi:** Toast báo thành công, sau khi `F5` vẫn giữ tên và SĐT mới. Nhập SĐT không hợp lệ (`123`) sẽ bị báo lỗi.
- [ ] **TC-212 — Đổi mật khẩu:**
  - **Bước làm:** Nhập **sai** mật khẩu hiện tại → báo lỗi `"Mat khau hien tai khong dung"`. Nhập **đúng** mật khẩu hiện tại + mật khẩu mới → báo đổi mật khẩu thành công → Đăng xuất và đăng nhập lại bằng mật khẩu mới.

---

## Phần 3: Đặt phòng, Thanh toán VNPay & Quản lý Đơn (GUEST)

> Đăng nhập bằng **`GUEST A`**.

### 3.1. Trang xác nhận đặt phòng (`/book`) — 1 phòng, nhiều phòng & URL lỗi
- [ ] **TC-301 — Kiểm tra chặn URL ngày không hợp lệ (chống âm đêm / âm tiền):**
  - **Bước làm:** Gõ trực tiếp URL: `http://localhost:3000/book?roomTypeId=1&checkIn=2026-12-20&checkOut=2026-12-18&guestCount=2&roomCount=1` (hoặc `checkIn = checkOut`).
  - **Kết quả mong đợi:** Không hiển thị số đêm âm hay tiền âm; hiển thị thông báo *"Thông tin đặt phòng hoặc khoảng ngày không hợp lệ"* kèm nút **Quay lại tìm phòng**.
- [ ] **TC-302 — Giữ chỗ 2 phòng cùng lúc (`roomCount = 2`):**
  - **Bước làm:**
    1. Mở `/search`, chọn `checkIn` = +5 ngày, `checkOut` = +7 ngày (2 đêm), `Số khách` = `4`, `Số phòng` = `2`. Ghi nhớ tồn kho của `Deluxe Ocean View` (ví dụ `6 phòng`).
    2. Bấm **Đặt ngay** → kiểm tra trang `/book`: hiển thị đúng `Số đêm: 2`, `Số phòng: 2`, `Số khách: 4`, giá `2.450.000 ₫ × 2 đêm × 2 phòng = 9.800.000 ₫`.
    3. Bấm **Giữ chỗ & Thanh toán**.
  - **Kết quả mong đợi:** Toast báo giữ chỗ thành công (10 phút), chuyển sang `/book/{id}/payment`. Mở tab khác vào `/search` đúng 2 ngày đó thấy tồn kho giảm **đúng 2 phòng** (`6 → 4`).
- [ ] **TC-303 — Chống double-submit (Redis Soft-Lock):**
  - **Bước làm:** Mở lại đúng URL `/book?...` vừa giữ chỗ của `GUEST A` (trong vòng 10 phút) và bấm **Giữ chỗ & Thanh toán** lần nữa cho cùng `roomTypeId` và cùng `checkIn`/`checkOut`.
  - **Kết quả mong đợi:** Backend từ chối (HTTP `409 Conflict` — `DuplicateHoldRequestException`), không trừ thêm kho.

### 3.2. Thanh toán VNPay Sandbox & Trang kết quả (`/book/[id]/payment` → `/payment/vnpay-return`)
> **Lưu ý về IPN trên máy Local:** Khi thanh toán trên VNPay Sandbox, trình duyệt luôn redirect về `http://localhost:3000/payment/vnpay-return`. Tuy nhiên **VNPay Server** cần gọi được tới `GET http://<public-host>/api/payments/vnpay/ipn` để xác nhận và chuyển đơn sang `CONFIRMED` (nếu test local chưa mở tunnel như `ngrok`, trạng thái trên server vẫn giữ `PENDING_PAYMENT` — đúng quy tắc bảo mật không tin Return URL).

- [ ] **TC-304 — Kiểm tra trang thanh toán & `vnp_ExpireDate`:**
  - **Bước làm:** Tại `/book/{id}/payment`, kiểm tra hiển thị đúng mã đặt phòng (`BK...`), tên khách sạn/loại phòng, tổng tiền, trạng thái `PENDING_PAYMENT`. Bấm **Thanh toán qua VNPay**.
  - **Kết quả mong đợi:** Trình duyệt chuyển sang `https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?...`; kiểm tra query `vnp_ExpireDate` trong URL không vượt quá thời điểm `holdExpiresAt` (tối đa 10 phút từ lúc giữ chỗ).
- [ ] **TC-305 — Kịch bản Huỷ thanh toán trên VNPay:**
  - **Bước làm:** Trên cổng VNPay Sandbox bấm **Huỷ thanh toán** → chuyển về `/payment/vnpay-return?vnp_ResponseCode=24&...`.
  - **Kết quả mong đợi:** Hiển thị tiêu đề **"Thanh toán chưa hoàn tất"** (*Khách hàng đã huỷ giao dịch thanh toán*), mã đặt phòng, nút **Thanh toán lại** và **Xem đơn đặt phòng**.
- [ ] **TC-306 — Kịch bản Thanh toán thành công trên VNPay Sandbox:**
  - **Bước làm:** Bấm **Thanh toán lại** → trên VNPay chọn ngân hàng **NCB** và nhập thẻ test:
    - Số thẻ: `9704198526191432198` | Tên chủ thẻ: `NGUYEN VAN A` | Ngày phát hành: `07/15` | OTP: `123456`
  - **Kết quả mong đợi:**
    - Chuyển về `/payment/vnpay-return?vnp_ResponseCode=00&...`, hiển thị đúng mã đặt phòng, số tiền (đã chia 100), mã giao dịch VNPay, ngân hàng, thời gian thanh toán và trạng thái đồng bộ từ máy chủ.
    - Nếu IPN đã gọi thành công tới Backend: đơn tự chuyển sang **`CONFIRMED`**, và hộp thư `GUEST A` nhận đủ **2 email**: *Xác nhận đặt phòng* + *Thanh toán thành công*.
- [ ] **TC-307 — Truy cập `/payment/vnpay-return` thiếu tham số:**
  - **Bước làm:** Mở trực tiếp `http://localhost:3000/payment/vnpay-return` không có query string.
  - **Kết quả mong đợi:** Hiện màn hình *"Không có thông tin giao dịch"* gọn gàng kèm nút về `/account/bookings` (không crash).

### 3.3. Lịch sử đặt phòng (`/account/bookings`), Huỷ đơn & Tự động hết hạn
- [ ] **TC-308 — Danh sách & bộ lọc trạng thái (`/account/bookings`):**
  - **Bước làm:** Mở `/account/bookings`, bấm lần lượt từng tab **Tất cả**, **Chờ thanh toán**, **Đã xác nhận**, **Đang lưu trú**, **Đã trả phòng**, **Đã huỷ / Hết hạn**.
  - **Kết quả mong đợi:** Sắp xếp mới nhất lên trên, số đếm trên tab khớp thực tế; đơn `PENDING_PAYMENT` có đồng hồ đếm ngược và nút **Tiếp tục thanh toán** + **Huỷ đơn**.
- [ ] **TC-309 — Hộp thoại `<dialog>` xác nhận huỷ & hoàn kho đúng `roomCount`:**
  - **Bước làm:** Trên đơn 2 phòng vừa giữ ở **TC-302**:
    1. Bấm **Huỷ đơn** → nhấn `Esc` → hộp thoại đóng, đơn **không** bị huỷ.
    2. Bấm **Huỷ đơn** → bấm ra vùng nền mờ bên ngoài → hộp thoại đóng, đơn **không** bị huỷ.
    3. Bấm **Huỷ đơn** → bấm **Xác nhận huỷ**.
  - **Kết quả mong đợi:** Toast báo huỷ thành công, đơn đổi sang badge **Đã huỷ (`CANCELLED`)**. Quay lại `/search` kiểm tra đúng 2 ngày đó thấy tồn kho tăng lại **đủ 2 phòng** (`4 → 6`).
- [ ] **TC-310 — Tự động hết hạn giữ chỗ sau 10 phút (`BookingExpirationScheduler`):**
  - **Bước làm:** Giữ chỗ 1 đơn mới (`PENDING_PAYMENT`) và **không** thanh toán. Chờ qua **10 phút + tối đa 60 giây**.
  - **Kết quả mong đợi:** Tải lại `/account/bookings` thấy đơn tự chuyển sang **`Hết hạn` (`EXPIRED`)** và số phòng trống tại `/search` tự động được hoàn lại.

---

## Phần 4: Vận hành Lễ tân (`/staff/*`)

### 4.1. Kiểm tra phân quyền & giao diện `/staff/*` theo loại tài khoản
- [ ] **TC-401 — `STAFF 0` (chưa được gán khách sạn) vào `/staff/*`:**
  - **Bước làm:** Đăng nhập **`STAFF 0`**, mở lần lượt `/staff`, `/staff/bookings`, `/staff/checkin`, `/staff/rooms`, `/staff/walk-in`.
  - **Kết quả mong đợi:** Cả 5 trang **KHÔNG** bị kẹt skeleton vô hạn; hiển thị rõ thông báo *"Chưa được gán khách sạn — Vui lòng liên hệ Admin để được gán khách sạn phụ trách"*.
- [ ] **TC-402 — `ADMIN` vào `/staff/*`:**
  - **Bước làm:** Đăng nhập **`ADMIN`**, mở lần lượt `/staff`, `/staff/bookings`, `/staff/checkin`, `/staff/rooms`, `/staff/walk-in`.
  - **Kết quả mong đợi:** Cả 5 trang **KHÔNG** kẹt skeleton; hiển thị dropdown chọn khách sạn (8 khách sạn) ở góc trên và tải đúng dữ liệu khi đổi khách sạn.

### 4.2. Nghiệp vụ Lễ tân với `STAFF 1` (Phụ trách Hotel #1 — Vinpearl Da Nang)
> Đăng nhập bằng **`STAFF 1`**.

- [ ] **TC-403 — Staff Dashboard & Timeline (`/staff`):**
  - **Bước làm:** Mở `/staff`.
  - **Kết quả mong đợi:** Hiển thị đúng tiêu đề `Vinpearl Resort & Spa Da Nang — 14 ngày tới`, lưới tình trạng tồn kho 14 ngày tới theo từng hạng phòng và bảng **Booking gần đây** của Hotel #1.
- [ ] **TC-404 — Đặt phòng tại quầy — Walk-in (`/staff/walk-in`):**
  - **Bước làm:**
    1. Lấy **User ID** của `GUEST A` (xem tại `/admin/users`, ví dụ `1`).
    2. Vào `/staff/walk-in`: chọn `Deluxe Ocean View`, ngày Check-in = **hôm nay**, Check-out = **ngày mai**, Số khách = `2`, Guest User ID = ID của `GUEST A` → bấm **Tạo Walk-in Booking**.
  - **Kết quả mong đợi:**
    - Toast và hộp kết quả hiện mã booking (`BK...`), trạng thái **`CONFIRMED`** ngay.
    - Tồn kho hôm nay của `Deluxe Ocean View` giảm 1.
    - Hộp thư `GUEST A` nhận được **email xác nhận đặt phòng** (`BookingConfirmedEvent`).
    - Kiểm tra sau ở `/admin/payments` sẽ thấy phát sinh bản ghi thanh toán **Tiền mặt (`CASH`) — Thành công (`SUCCESS`)**, mã GD `CASH-BK...` khớp doanh thu Dashboard.
- [ ] **TC-405 — Danh sách đơn (`/staff/bookings`) & Check-in / Check-out (`/staff/checkin`):**
  - **Bước làm:**
    1. Mở `/staff/bookings`: xác nhận chỉ hiển thị đơn của **Hotel #1** (không thấy đơn của Hotel #2..#8); thử lọc theo trạng thái.
    2. Mở `/staff/checkin`: ở tab **Check-in**, thấy đơn Walk-in (`CONFIRMED`) vừa tạo → bấm **Xác nhận Check-in**.
    3. Chuyển sang tab **Check-out**: thấy đúng đơn đó ở trạng thái **Đang ở** → bấm **Xác nhận Check-out**.
  - **Kết quả mong đợi:** Toast báo thành công sau mỗi bước; kiểm tra lại ở `/staff/bookings` (và bên tài khoản `GUEST A` ở `/account/bookings`) thấy trạng thái là **`Đã trả phòng` (`CHECKED_OUT`)**.
- [ ] **TC-406 — Quản lý trạng thái phòng vật lý & tự động trừ/cộng tồn kho khi `MAINTENANCE` (`/staff/rooms`):**
  - **Bước làm:**
    1. Vào `/search` ghi nhận số phòng trống hiện tại của `Deluxe Ocean View` cho ngày mai (ví dụ `6 phòng`).
    2. Vào `/staff/rooms` → chọn `Deluxe Ocean View` → thấy 6 phòng `1101`..`1106`.
    3. Đổi phòng `1101` từ **Trống (`AVAILABLE`)** → **Dọn phòng (`CLEANING`)** → tải `/search` thấy tồn kho vẫn giữ `6`.
    4. Đổi phòng `1101` sang **Bảo trì (`MAINTENANCE`)** → toast báo thành công → tải lại `/search` cho ngày mai.
    5. Đổi phòng `1101` trở lại **Trống (`AVAILABLE`)** → tải lại `/search` cho ngày mai.
  - **Kết quả mong đợi:** Khi chuyển sang `MAINTENANCE`, tồn kho bán giảm ngay đi 1 (`6 → 5`); khi chuyển khỏi `MAINTENANCE`, tồn kho tăng lại (`5 → 6`).
- [ ] **TC-407 — `STAFF` truy cập `/account/bookings`:**
  - **Bước làm:** Khi đăng nhập `STAFF 1`, mở `/account/bookings`.
  - **Kết quả mong đợi:** Hiển thị thông báo thân thiện hướng dẫn chuyển sang `/staff/bookings` (không báo lỗi 403 trắng trang).

---

## Phần 5: Quản trị Hệ thống (`/admin/*`)

> Đăng nhập bằng **`ADMIN`**.

### 5.1. Tổng quan Dashboard (`/admin`)
- [ ] **TC-501 — KPI Dashboard:**
  - **Bước làm:** Mở `/admin`.
  - **Kết quả mong đợi:** Hiển thị đủ thẻ KPI: Booking hôm nay, Tổng booking, Đã xác nhận hôm nay, Chờ thanh toán hôm nay, Doanh thu hôm nay, Doanh thu tháng này, Tổng khách sạn, Tổng phòng, Tổng người dùng. Doanh thu cộng cả đơn Walk-in (`CONFIRMED`/`CHECKED_OUT`) và đơn VNPay đã chốt.

### 5.2. Quản lý Khách sạn — Khóa / Mở khóa, KHÔNG xóa (`/admin/hotels`)
- [ ] **TC-502 — Tạo & Sửa khách sạn:**
  - **Bước làm:** Bấm **+ Thêm khách sạn**, tạo *"Test Resort Hue"* → thấy xuất hiện trong bảng và trên `/hotels`. Bấm **Sửa**, đổi SĐT/địa chỉ → bấm **Lưu** → toast báo thành công.
- [ ] **TC-503 — Khóa khách sạn & kiểm tra hiển thị "Tạm khóa" + "Hết phòng" (QUAN TRỌNG):**
  - **Bước làm:**
    1. Ở `/admin/hotels`, bấm nút **Khóa** ở **Hotel #8 (Pullman Vung Tau Resort)** → xác nhận.
    2. Kiểm tra bảng `/admin/hotels`: khách sạn **không bị xóa**, trạng thái đổi thành badge đỏ **Tạm khóa**, nút đổi thành **Mở khóa**.
    3. Mở `/hotels`: Hotel #8 vẫn hiển thị với badge đỏ **Tạm khóa** và ảnh làm mờ nhẹ.
    4. Mở `/hotels/8`: có banner đỏ *"Khách sạn đang tạm khóa"*, badge **Tạm khóa**, mọi hạng phòng bên dưới hiện badge **Hết phòng** và nút **Hết phòng** bị disable.
    5. Mở `/search` tìm phòng ngày mai → ngày kia: các hạng phòng của Hotel #8 vẫn hiển thị với trạng thái **Hết phòng** (`availableRooms = 0`), nút đặt bị disable.
    6. Thử truy cập thẳng `/book?roomTypeId=17&checkIn=<ngày mai>&checkOut=<ngày kia>&guestCount=2&roomCount=1` → thấy badge **Hết phòng** và nút đặt bị vô hiệu hóa (và nếu gọi thẳng API `POST /api/bookings/hold` cũng bị Backend chặn `400`).
    7. Quay lại `/admin/hotels`, bấm **Mở khóa** (hoặc mở modal **Sửa** và tick lại checkbox *"Đang hoạt động"*) cho Hotel #8 → kiểm tra `/hotels/8` và `/search` mở đặt lại bình thường.

### 5.3. Quản lý Hạng phòng — Đóng bán / Mở bán hiển thị "Hết phòng", KHÔNG xóa (`/admin/room-types`)
- [ ] **TC-504 — Tạo & Sửa hạng phòng:**
  - **Bước làm:** Vào `/admin/room-types`, lọc theo khách sạn → bấm **+ Thêm loại phòng** → tạo 1 hạng phòng mới → bấm **Sửa** cập nhật giá/mô tả → lưu thành công.
- [ ] **TC-505 — Đóng bán / Mở bán hạng phòng & không lỗi 500 (QUAN TRỌNG):**
  - **Bước làm:**
    1. Trên `/admin/room-types`, chọn 1 hạng phòng đã có tồn kho/booking (ví dụ `Executive Suite Panorama` của Hotel #1) → bấm **Đóng bán** → xác nhận.
    2. Kiểm tra bảng `/admin/room-types`: **KHÔNG** lỗi 500, **KHÔNG** bị xóa khỏi danh sách; badge chuyển sang đỏ **Hết phòng**, nút đổi thành **Mở bán**.
    3. Mở `/hotels/1` và `/search`: `Executive Suite Panorama` vẫn hiển thị với badge đỏ **Hết phòng** và nút đặt bị disable.
    4. Mở `/staff/walk-in` (chọn Hotel #1): trong dropdown Loại phòng, `Executive Suite Panorama` hiển thị `(Hết phòng)` và bị disable.
    5. Quay lại `/admin/room-types` bấm **Mở bán** (hoặc tick checkbox *"Đang mở bán"* trong modal Sửa) → hạng phòng hoạt động lại bình thường.

### 5.4. Quản lý Phòng (`/admin/rooms`), Đặt phòng (`/admin/bookings`) & Thanh toán (`/admin/payments`)
- [ ] **TC-506 — Thêm phòng vật lý & đổi trạng thái (`/admin/rooms`):**
  - **Bước làm:** Chọn Hotel #1 → chọn `Deluxe Ocean View` → bấm **+ Thêm phòng**, thêm phòng `1107` tầng `1` → kiểm tra `/search` tồn kho tăng lên `7 phòng`. Đổi `1107` sang `MAINTENANCE` → tồn kho giảm về `6 phòng`.
- [ ] **TC-507 — Quản lý Đặt phòng (`/admin/bookings`):**
  - **Bước làm:** Kiểm tra hiển thị booking của **tất cả** khách sạn; thử lọc theo từng khách sạn và từng trạng thái; thử bấm **Check-in**, **Check-out**, **Hủy** và xác nhận có toast phản hồi rõ ràng.
- [ ] **TC-508 — Đối soát Thanh toán (`/admin/payments`):**
  - **Bước làm:** Mở `/admin/payments`.
  - **Kết quả mong đợi:** Hiển thị cả giao dịch **VNPay** (từ Phần 3) lẫn giao dịch **Tiền mặt (`CASH` — `Thành công`)** phát sinh từ đơn Walk-in ở **TC-404**, đúng mã booking, số tiền, mã giao dịch và thời gian.

### 5.5. Quản lý Người dùng (`/admin/users`)
- [ ] **TC-509 — Hiển thị badge `UNVERIFIED` & lọc theo vai trò:**
  - **Bước làm:** Mở `/admin/users`, tìm dòng của tài khoản `GUEST U` (chưa xác thực OTP).
  - **Kết quả mong đợi:** Ô trạng thái hiển thị badge màu vàng **`Chưa xác thực`** (không bị trống). Thử lọc `Khách`, `Nhân viên`, `Admin` hoạt động chính xác.
- [ ] **TC-510 — Tạo nhân viên & kiểm tra chống trùng email không phân biệt hoa/thường:**
  - **Bước làm:**
    1. Tạo `STAFF 2` với `staff2@example.com`, gán Hotel #2 → tạo thành công, trạng thái `Hoạt động` ngay không cần OTP.
    2. Thử tạo tiếp nhân viên với email `STAFF2@Example.com` (khác hoa/thường) → phải nhận toast lỗi **`409 Conflict`** (email đã tồn tại), **KHÔNG** nổ lỗi `500`.
- [ ] **TC-511 — Chống Admin tự khóa mình & Khóa/Mở khóa user khác:**
  - **Bước làm:**
    1. Ở dòng tài khoản `ADMIN` đang đăng nhập, bấm nút **Khóa** → toast đỏ báo `"Không thể tự khóa tài khoản của chính mình"` (`400 Bad Request`).
    2. Ở dòng `GUEST B`, bấm **Khóa** → chuyển sang **`Khóa`**. Thử đăng nhập `GUEST B` ở cửa sổ ẩn danh → bị chặn. Nếu `GUEST B` đang mở sẵn phiên ở tab khác → gọi API/tải lại `/account/profile` bị chặn ngay lập tức.
    3. Bấm **Mở khóa** cho `GUEST B` → đăng nhập lại bình thường.
- [ ] **TC-512 — Phân công khách sạn cho `STAFF`:**
  - **Bước làm:** Ở dòng `STAFF 2`, đổi dropdown KS phụ trách sang Hotel #3 (rồi `— Chưa gán —`) → toast báo thành công. (Xác nhận với `GUEST`/`ADMIN` không hiển thị dropdown gán khách sạn, và nếu gọi API `PATCH /api/admin/users/{guestId}/assign-hotel` trực tiếp sẽ bị Backend trả `400`).

### 5.6. Báo cáo Tỷ lệ lấp đầy (`/admin/reports`)
- [ ] **TC-513 — Báo cáo Occupancy mặc định có dữ liệu ngay:**
  - **Bước làm:** Mở `/admin/reports`.
  - **Kết quả mong đợi:** Khoảng ngày mặc định tự đặt từ **đầu tháng hiện tại → +30 ngày tới** nên biểu đồ có dữ liệu ngay lần mở đầu tiên (không trống). Đổi khách sạn và chuyển qua lại **Theo tháng (`MONTH`)**, **Theo quý (`QUARTER`)**, **Theo năm (`YEAR`)** → biểu đồ cập nhật tỷ lệ `%` và `số đêm đã đặt / tổng phòng-đêm` chính xác.

---

## Phần 6: Kiểm thử Bảo mật, API Edge Cases & Responsive

> Phần này sử dụng PowerShell (`Invoke-RestMethod` / `curl.exe`) kết hợp trình duyệt.
> **Mẹo lấy nhanh JWT để test API Backend:** Đăng nhập qua API:
> ```powershell
> $guestToken = (Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/auth/login" -ContentType "application/json" -Body '{"email":"guest1@example.com","password":"YourPassword"}').accessToken
> $staffToken = (Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/auth/login" -ContentType "application/json" -Body '{"email":"staff1@example.com","password":"YourPassword"}').accessToken
> $adminToken = (Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/auth/login" -ContentType "application/json" -Body '{"email":"admin@example.com","password":"YourPassword"}').accessToken
> ```

### 6.1. Phân quyền 2 lớp: RBAC & Data Scope (`@hotelAccess`)
- [ ] **TC-601 — Chặn route trên Frontend (`middleware.ts`):**
  - Đăng nhập `GUEST A`, truy cập `/staff` và `/admin` → redirect về `/login`.
  - Đăng nhập `STAFF 1`, truy cập `/admin` và `/admin/users` → redirect về `/login`.
- [ ] **TC-602 — Chặn quyền vai trò ở Backend:**
  ```powershell
  curl.exe -i -H "Authorization: Bearer $guestToken" http://localhost:8080/api/admin/users
  curl.exe -i -H "Authorization: Bearer $staffToken" http://localhost:8080/api/admin/payments
  ```
  - **Kết quả mong đợi:** Đều trả **`403 Forbidden`**.
- [ ] **TC-603 — Chặn truy cập chéo khách sạn của `STAFF 1` (`@hotelAccess`):**
  ```powershell
  # STAFF 1 chi phu trach Hotel #1 -> thu xem Hotel #2 (hotelId=2, roomTypeId=4)
  curl.exe -i -H "Authorization: Bearer $staffToken" "http://localhost:8080/api/admin/dashboard/timeline?hotelId=2&from=2026-12-16&to=2026-12-20"
  curl.exe -i -H "Authorization: Bearer $staffToken" "http://localhost:8080/api/rooms?roomTypeId=4"
  ```
  - **Kết quả mong đợi:** Đều trả **`403 Forbidden`**.
- [ ] **TC-604 — Chặn `GUEST B` xem hoặc huỷ đơn của `GUEST A`:**
  - Dùng `$guestBToken` gọi `GET /api/bookings/{bookingIdCuaGuestA}` và `POST /api/bookings/{bookingIdCuaGuestA}/cancel` → trả **`403 Forbidden`**.

### 6.2. Bảo mật nâng cao & Phòng chống lỗi 500
- [ ] **TC-605 — Chặn Open Redirect trên `/login`:**
  - **Bước làm:** Mở lần lượt 3 URL sau rồi đăng nhập thành công:
    - `http://localhost:3000/login?redirectTo=https://example.com`
    - `http://localhost:3000/login?redirectTo=//example.com`
    - `http://localhost:3000/login?redirectTo=/\example.com`
  - **Kết quả mong đợi:** Sau khi đăng nhập, trình duyệt đều chuyển về **`http://localhost:3000/`**, tuyệt đối không ra domain ngoài.
- [ ] **TC-606 — Khóa tuyệt đối endpoint confirm thủ công:**
  ```powershell
  curl.exe -i -X POST -H "Authorization: Bearer $adminToken" http://localhost:8080/api/bookings/1/confirm
  ```
  - **Kết quả mong đợi:** **`403 Forbidden`** với mọi vai trò (`GUEST`, `STAFF`, `ADMIN`).
- [ ] **TC-607 — Chặn giả mạo chữ ký VNPay IPN:**
  ```powershell
  curl.exe -s "http://localhost:8080/api/payments/vnpay/ipn?vnp_TxnRef=FAKE-1&vnp_Amount=10000&vnp_ResponseCode=00&vnp_SecureHash=invalidhash"
  ```
  - **Kết quả mong đợi:** `{"RspCode":"97","Message":"Invalid signature"}`, không thay đổi dữ liệu.
- [ ] **TC-608 — Kiểm tra CSRF (`Origin`) & validate `id` trên Next.js BFF:**
  ```powershell
  curl.exe -i -X POST -H "Origin: https://evil.example" -H "Content-Type: application/json" -d "{}" http://localhost:3000/api/auth/logout
  curl.exe -i -X POST -H "Origin: https://evil.example" -H "Content-Type: application/json" -d "{}" http://localhost:3000/api/auth/register
  curl.exe -i http://localhost:3000/api/bookings/abc
  ```
  - **Kết quả mong đợi:** Hai lệnh đầu trả **`403 Forbidden`** (`Origin không hợp lệ`); lệnh thứ 3 trả **`400 Bad Request`** (`Mã đặt phòng không hợp lệ`).
- [ ] **TC-609 — Ẩn chi tiết hạ tầng ở `/actuator/health` & bắt lỗi Enum không trả 500:**
  ```powershell
  curl.exe -s http://localhost:8080/actuator/health
  curl.exe -i -H "Authorization: Bearer $adminToken" "http://localhost:8080/api/admin/users?role=INVALID_ROLE"
  ```
  - **Kết quả mong đợi:**
    - `/actuator/health` chỉ trả `{"status":"UP"}` (không lộ chi tiết DB/Redis/disk ra công khai).
    - `?role=INVALID_ROLE` trả **`400 Bad Request`** (không nổ `500`).
- [ ] **TC-610 — Chống Overbooking khi tranh chấp phòng cuối cùng:**
  - **Bước làm:** Chọn 1 hạng phòng có 1 phòng trống cuối cùng (có thể giữ trước 5 phòng hoặc chuyển 5 phòng sang `MAINTENANCE` để chỉ còn 1). Mở 2 cửa sổ trình duyệt đăng nhập `GUEST A` và `GUEST B`, cùng mở `/book` cho cùng ngày và bấm **Giữ chỗ & Thanh toán** cùng lúc.
  - **Kết quả mong đợi:** Chỉ **1 người** tạo booking thành công; người còn lại báo hết phòng (`409 Conflict`), tồn kho không bao giờ âm.

### 6.3. Responsive & Mobile UX
- [ ] **TC-611 — Kiểm thử màn hình điện thoại (`390×844` trên DevTools):**
  - **Bước làm:** Bật Device Toolbar `390×844`, duyệt qua `/`, `/hotels`, `/hotels/1`, `/search`, `/book`, `/account/bookings`, `/account/profile`, `/forgot-password`, `/payment/vnpay-return`, `/staff`, `/admin`.
  - **Kết quả mong đợi:** Menu hamburger trên Navbar mở/đóng mượt và đủ mục theo vai trò; các bảng có cuộn ngang (`overflow-x-auto`), không tràn khung hay đè nút.

---

## Ghi chú Kết quả Kiểm thử

| Ngày test | Người test | Môi trường (Docker / Local) | Số TC Đạt | Số TC Lỗi | Ghi chú lỗi cần xử lý |
| --- | --- | --- | :---: | :---: | --- |
| | | | / 65 | | |
