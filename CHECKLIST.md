# CHECKLIST.md — Kiểm tra Hiện trạng Hệ thống Hotel Booking

> Tài liệu tổng hợp toàn bộ các hạng mục **đã xây dựng**, **đang ở chế độ giả lập/chưa hoàn thiện**, và **chưa xây dựng** dựa trên kiểm tra trực tiếp mã nguồn Backend (`Spring Boot 3.3 / Java 21`) và Frontend (`Next.js 14 / TypeScript`).

**Quy ước trạng thái:**
- `[x]` Đã xây dựng đầy đủ trong mã nguồn
- `[ ]` Chưa xây dựng hoặc cần hoàn thiện thêm (xem ghi chú chi tiết)

---

## 1. Kiến trúc, Cơ sở dữ liệu & Hạ tầng

- [x] Khởi tạo dự án Backend **Java 21 + Spring Boot 3.3.4** (`pom.xml`, `HotelBookingApplication.java`)
- [x] Khởi tạo dự án Frontend **Next.js 14 App Router + TypeScript + Tailwind CSS + Recharts** (`hotel-booking-frontend/`)
- [x] Quản lý schema PostgreSQL 16 bằng **Flyway** (`ddl-auto: validate`) với 11 bản migration:
  - `V1__init.sql` (users, roles, cấu trúc khởi tạo)
  - `V2__create_inventory_tables.sql` (hotels, room_types, rooms, amenities)
  - `V3__create_room_availability.sql` (tồn kho phòng theo ngày)
  - `V4__add_room_type_base_price.sql` (giá cơ bản theo hạng phòng)
  - `V5__create_booking_table.sql` (đơn đặt phòng)
  - `V6__create_payment_table.sql` (giao dịch thanh toán)
  - `V7__create_payment_transaction_log.sql` (log chi tiết giao dịch)
  - `V8__create_notification_log.sql` (log gửi thông báo)
  - `V9__create_hotel_image_table.sql` (hình ảnh khách sạn)
  - `V10__seed_comprehensive_hotel_data.sql` (dữ liệu mẫu tổng hợp)
  - `V11__add_room_type_is_active.sql` (`room_type.is_active` đóng/mở bán và `booking.room_count`)
- [x] Tích hợp **Redis 7** cho OTP và khóa giữ phòng phân tán (`RoomLockService`, `OtpService`)
- [x] Đóng gói Backend bằng **Dockerfile** (multi-stage build, non-root user), Frontend bằng **Dockerfile** multi-stage (`hotel-booking-frontend/Dockerfile`, `output: "standalone"` khi `DOCKER_BUILD=true`) và **Docker Compose** (`postgres`, `redis`, `app`, `frontend`)
- [x] Thiết lập **CI Pipeline** bằng GitHub Actions (`.github/workflows/ci.yml`) tự động chạy `mvn -B test`, `npm run lint` và `npm run build`
- [x] Tích hợp **Spring Boot Actuator** (`/actuator/health`, `/actuator/info`, `/actuator/metrics`, `/actuator/prometheus`)
- [x] Xử lý lỗi tập trung với `GlobalExceptionHandler`, `ErrorResponse` và bộ domain exceptions (`ApiException`, `OutOfStockException`, `DuplicateHoldRequestException`, ...)
- [x] Tài liệu hướng dẫn triển khai an toàn (`SAFE_DEPLOYMENT.md`) và file mẫu cấu hình (`.env.example`)
- [ ] **API Documentation (Swagger / OpenAPI)**: Chưa tích hợp `springdoc-openapi` để sinh tài liệu Swagger UI tự động

---

## 2. Xác thực (Authentication) & Phân quyền (RBAC)

- [x] Đăng ký tài khoản khách (`POST /api/auth/register`) kèm gửi mã OTP qua email
- [x] Gửi lại OTP có cooldown 60s (`POST /api/auth/otp/send`) và xác thực OTP có TTL 300s, giới hạn tối đa 5 lần sai (`POST /api/auth/otp/verify`)
- [x] Đăng nhập (`POST /api/auth/login`) trả về Access Token (30 phút) & Refresh Token (7 ngày) ký bằng JWT (`jjwt 0.12.6`)
- [x] Làm mới phiên đăng nhập (`POST /api/auth/refresh`) và kiểm tra phiên hiện tại (`GET /api/auth/me`)
- [x] Cấu hình **Spring Security Stateless JWT** (`SecurityConfig`, `JwtAuthenticationFilter`, `BCryptPasswordEncoder`, CORS có kiểm soát origin)
- [x] Phân quyền 3 vai trò (`ROLE_GUEST`, `ROLE_STAFF`, `ROLE_ADMIN`) bằng `@PreAuthorize`
- [x] Phân quyền theo phạm vi dữ liệu (**Data Scope / Ownership**) qua `HotelAccess` bean (`STAFF` chỉ xem/thao tác trên `assignedHotel`, `GUEST` chỉ thao tác trên đơn của mình)
- [x] Lớp **Next.js BFF Route Handlers** (`/api/auth/*`, `/api/backend/[...path]`) lưu JWT an toàn trong **HttpOnly Cookie**
- [x] Bảo vệ route mức UX trên Frontend (`hotel-booking-frontend/src/middleware.ts`) cho `/admin/*`, `/staff/*`, `/account/*`, `/book/*`
- [x] **Quên mật khẩu / Đặt lại mật khẩu (Forgot & Reset Password)**: API `POST /api/auth/forgot-password`, `POST /api/auth/reset-password` (OTP Redis namespace `password_reset`, chống email enumeration, template email `password-reset-otp-email.html`) và trang UI `/forgot-password`
- [x] **Đổi mật khẩu & Cập nhật thông tin cá nhân (Profile)**: API `GET/PUT /api/auth/profile`, `POST /api/auth/change-password` (`@PreAuthorize("isAuthenticated()")`, tách khỏi danh sách `permitAll()` trong `SecurityConfig`) và trang UI `/account/profile`
- [ ] **Thu hồi token (Token Blacklist / Logout phía server)**: Logout hiện xóa cookie phía Next.js, chưa thu hồi refresh token trong Redis/DB ở backend

---

## 3. Quản lý Danh mục & Tồn kho (Inventory & Availability)

- [x] Quản lý Khách sạn (`HotelController`): xem danh sách/chi tiết công khai (`GET`), tạo/cập nhật/khóa & mở khóa (`PATCH /api/hotels/{id}/toggle-active`) cho `ADMIN` (không xóa khách sạn, khách sạn tạm khóa không thể đặt phòng), hỗ trợ danh sách ảnh (`HotelImage`)
- [x] Quản lý Hạng phòng (`RoomTypeController`): xem theo khách sạn (`GET`), tạo/cập nhật/đóng & mở bán (`PATCH /api/room-types/{id}/toggle-active`) cho `ADMIN` (không xóa hạng phòng, đóng bán hiển thị **Hết phòng**), quản lý giá cơ bản & tiện ích (`Amenity`)
- [x] Quản lý Phòng vật lý (`RoomController`): xem theo hạng phòng (`ADMIN`/`STAFF`), tạo & cập nhật (`ADMIN`), đổi trạng thái phòng `AVAILABLE`/`CLEANING`/`MAINTENANCE`... (`PATCH /api/rooms/{id}/status` cho `ADMIN`/`STAFF`)
- [x] Quản lý tồn kho phòng theo ngày (`RoomAvailability`, khởi tạo trước `365` ngày theo cấu hình `app.availability.init-horizon-days`)
- [x] Tìm kiếm phòng trống công khai (`GET /api/availability/search`) theo `hotelId`, `checkIn`, `checkOut`, `guests`, `rooms`
- [ ] **Upload ảnh thực tế (Storage/S3/MinIO/Cloudinary)**: Hiện lưu URL ảnh trong DB, chưa có API upload file ảnh từ máy tính
- [ ] **Giá động theo mùa / ngày lễ (Dynamic Pricing)**: Hiện tính theo `basePricePerNight`, chưa có bảng giá theo khoảng ngày/cuối tuần

---

## 4. Đặt phòng & Vận hành Khách sạn (Booking & Operations)

- [x] Giữ phòng trực tuyến (`POST /api/bookings/hold` cho `GUEST`) với khóa phân tán **Redis** (`RoomLockService`) chống race condition / overbooking
- [x] Thời gian giữ phòng mặc định **10 phút** (`hold-duration-minutes: 10`) và tác vụ định kỳ **BookingExpirationScheduler** (quét mỗi 60s) tự động giải phóng phòng hết hạn
- [x] Khóa endpoint confirm demo (`POST /api/bookings/{id}/confirm` đặt `@PreAuthorize("denyAll()")`) để bắt buộc xác nhận qua thanh toán hợp lệ
- [x] Xem danh sách đơn của tôi (`GET /api/bookings/me`) và chi tiết đơn (`GET /api/bookings/{id}`)
- [x] Hủy đơn đặt phòng (`POST /api/bookings/{id}/cancel`) theo quyền sở hữu / `STAFF` / `ADMIN`
- [x] Đặt phòng tại quầy cho khách vãng lai (`POST /api/bookings/walk-in` cho `STAFF`/`ADMIN`)
- [x] Nghiệp vụ Lễ tân: **Check-in** (`POST /api/bookings/{id}/check-in`) và **Check-out** (`POST /api/bookings/{id}/check-out`)
- [ ] **Chính sách hủy phòng & Hoàn tiền (Cancellation Policy / Refund)**: Hủy đơn đã có, nhưng chưa có nghiệp vụ tính phí hủy và gọi API hoàn tiền VNPay

---

## 5. Thanh toán (Payment — VNPay Sandbox)

- [x] Tạo giao dịch & sinh URL thanh toán **VNPay Sandbox** (`POST /api/payments/bookings/{bookingId}/create`, đồng bộ `vnp_ExpireDate` không vượt quá `holdExpiresAt` 10 phút)
- [x] Xác nhận thanh toán **Server-to-Server qua VNPay IPN** (`GET /api/payments/vnpay/ipn`) có kiểm tra chữ ký **HMAC** và tự động chuyển trạng thái booking sang `CONFIRMED`
- [x] Endpoint Return URL (`GET /api/payments/vnpay/return`) hiển thị trạng thái tạm thời (không dùng để chốt đơn)
- [x] Lưu lịch sử giao dịch và log đối soát (`Payment`, `PaymentTransactionLog`)
- [x] Xem chi tiết giao dịch (`GET /api/payments/{id}`) và danh sách đối soát cho Admin (`GET /api/admin/payments`)
- [x] **Trang UI kết quả trả về VNPay trên Frontend** (`/payment/vnpay-return`): hiển thị mã phản hồi VNPay, thông tin giao dịch và tự động polling `/api/bookings/me` để đối chiếu trạng thái xác thực từ server IPN; cập nhật mặc định `VNPAY_RETURN_URL` trong `application.yml` và `.env.example`

---

## 6. Thông báo (Notifications)

- [x] Gửi email HTML qua **Gmail SMTP + Thymeleaf** (`EmailService`) với 4 template hoàn chỉnh:
  - `otp-email.html` (mã xác thực OTP đăng ký)
  - `password-reset-otp-email.html` (mã OTP đặt lại mật khẩu)
  - `booking-confirm-email.html` (xác nhận đặt phòng)
  - `payment-success-email.html` (xác nhận thanh toán thành công)
- [x] Kiến trúc bất đồng bộ theo sự kiện (`AsyncConfig`, `BookingConfirmedEvent`, `PaymentSuccessEvent`, `NotificationEventListener`)
- [x] Ghi nhận nhật ký thông báo vào DB (`NotificationLog`, `NotificationStatus`, `NotificationChannel`)
- [ ] **Tích hợp Zalo ZNS thật**: `ZaloNotificationService` mới chạy chế độ giả lập (`app.zalo.enabled=false`) và chưa có cơ chế tự động refresh `access_token` của Zalo OA

---

## 7. Quản trị & Báo cáo (Admin & Reporting)

- [x] Admin Dashboard tổng hợp số liệu (`GET /api/admin/dashboard/summary`)
- [x] Lịch vận hành Timeline theo khách sạn & khoảng ngày (`GET /api/admin/dashboard/timeline` cho `ADMIN`/`STAFF`)
- [x] Quản lý người dùng & nhân viên (`AdminUserController`): xem danh sách/chi tiết, tạo tài khoản `STAFF` (`POST /api/admin/users/staff`), khóa/mở khóa tài khoản (`PATCH /{id}/toggle-lock`), phân công khách sạn (`PATCH /{id}/assign-hotel`)
- [x] Danh sách booking cho Admin/Staff có lọc theo `hotelId` và `status` (`GET /api/admin/bookings`)
- [x] Báo cáo tỷ lệ lấp đầy phòng (`GET /api/reports/occupancy` theo `DAY`/`WEEK`/`MONTH`, chỉ `ADMIN`)
- [ ] **Báo cáo doanh thu chi tiết & Xuất file (Excel/CSV/PDF)**: Hiện mới có báo cáo tỷ lệ lấp đầy và số liệu tổng quan dashboard, chưa có tính năng export báo cáo

---

## 8. Giao diện Người dùng (Frontend — Next.js 14)

- [x] Trang công khai: Trang chủ (`/`), Danh sách khách sạn (`/hotels`), Chi tiết khách sạn (`/hotels/[id]`), Tìm phòng (`/search`)
- [x] Luồng xác thực: Đăng nhập (`/login`), Đăng ký (`/register`), Xác thực OTP (`/verify-otp`), Quên & đặt lại mật khẩu (`/forgot-password`)
- [x] Luồng tài khoản & đặt phòng: Lịch sử đặt phòng (`/account/bookings` có lọc trạng thái, đếm ngược giữ chỗ, tiếp tục thanh toán & hộp thoại `<dialog>` xác nhận huỷ đơn), Hồ sơ & đổi mật khẩu (`/account/profile`), Xác nhận giữ chỗ (`/book`), Thanh toán VNPay (`/book/[id]/payment`) và Trang kết quả thanh toán (`/payment/vnpay-return`)
- [x] Giao diện Nhân viên (`/staff`): Tổng quan (`/staff`), Quản lý booking (`/staff/bookings`), Check-in/Check-out (`/staff/checkin`), Trạng thái phòng (`/staff/rooms`), Tạo đơn tại quầy (`/staff/walk-in`)
- [x] Giao diện Quản trị (`/admin`): Tổng quan (`/admin`), Khách sạn (`/admin/hotels`), Hạng phòng (`/admin/room-types`), Phòng (`/admin/rooms`), Đơn đặt phòng (`/admin/bookings`), Thanh toán (`/admin/payments`), Người dùng (`/admin/users`), Báo cáo biểu đồ Recharts (`/admin/reports`)
- [ ] **Đánh giá & Nhận xét khách sạn (Reviews/Ratings)** và **Mã giảm giá (Voucher/Promotions)**: Chưa có ở cả Backend và Frontend

---

## 9. Kiểm thử & Đánh giá Hiệu năng (Testing & Performance)

- [x] Unit tests Backend (15 bộ test — **113 test cases pass**):
  - `AuthServiceTest`, `JwtTokenProviderTest`, `SecurityRegressionTest`
  - `OtpServiceTest`
  - `HotelServiceTest`, `RoomTypeServiceTest`, `AvailabilityServiceTest`
  - `BookingServiceTest`, `BookingExpirationSchedulerTest`
  - `VNPayGatewayServiceTest`, `PaymentServiceTest`
  - `ReportServiceTest`, `AdminUserServiceTest`, `AdminDashboardServiceTest`, `NotificationServiceTest`
- [x] Integration test chống race condition đặt phòng (`BookingRaceConditionIT` sử dụng **Testcontainers** PostgreSQL + Redis)
- [x] Kịch bản và báo cáo kiểm thử hiệu năng (`performance-test.mjs`, `PERFORMANCE_REPORT.md`, `performance-*.json`)
- [ ] **Automated tests Frontend**: Chưa có unit/component test (Jest/Vitest) và E2E test (Playwright/Cypress)

---

## Tóm tắt ưu tiên đề xuất tiếp theo

1. **Tích hợp Swagger / OpenAPI (`springdoc-openapi`)** cho tài liệu API tự động.
2. **Bổ sung automated tests Frontend** (Vitest/Jest hoặc Playwright E2E cho luồng đặt phòng & thanh toán).
3. **Thu hồi Refresh Token phía server (Redis blacklist/rotation)** khi đăng xuất hoặc đổi mật khẩu.
4. **Mở rộng nghiệp vụ nâng cao** (nếu cần): Chính sách hủy/hoàn tiền VNPay, Giá động theo mùa, Upload ảnh lên Object Storage (MinIO/S3), Đánh giá khách sạn & Voucher, Zalo OA token auto-refresh.
