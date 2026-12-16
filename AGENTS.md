# AGENTS.md — Hotel Booking System

Hướng dẫn chung cho mọi AI coding agent khi làm việc trên repository **Hotel Booking System**.

---

## 1. Tổng quan dự án

Hệ thống tìm kiếm, đặt phòng và vận hành khách sạn gồm 2 thành phần chính trong cùng repository:

| Thành phần | Đường dẫn | Công nghệ |
| --- | --- | --- |
| **Backend API** | `src/` (`pom.xml`) | Java 21, Spring Boot 3.3.4, Spring Security (Stateless JWT), Spring Data JPA, Flyway, PostgreSQL 16, Redis 7, Thymeleaf + Gmail SMTP, VNPay Sandbox |
| **Frontend Web** | `hotel-booking-frontend/` | Next.js 14 (App Router), React 18, TypeScript 5, Tailwind CSS 3, Recharts |
| **Hạ tầng / DevOps** | `Dockerfile`, `hotel-booking-frontend/Dockerfile`, `docker-compose.yml`, `.github/workflows/ci.yml` | Docker Multi-stage build (Backend & Frontend), PostgreSQL 16, Redis 7, GitHub Actions CI |

### Kiến trúc tổng quát

```text
Browser → Next.js 14 (HttpOnly Cookie BFF / Route Handlers) → Spring Boot REST API (:8080)
                                                               ├── PostgreSQL 16 + Flyway (schema & seed)
                                                               ├── Redis 7 (OTP TTL, cooldown, room hold lock)
                                                               ├── Gmail SMTP (OTP, booking & payment emails)
                                                               └── VNPay Sandbox (payment URL & signed IPN)
```

---

## 2. Cấu trúc thư mục chính

### Backend (`src/main/java/com/hotel/booking/`)
- `auth/` — Đăng ký, đăng nhập, refresh token, xác thực OTP, quên/đặt lại mật khẩu, hồ sơ cá nhân (`/api/auth/profile`), đổi mật khẩu (`/api/auth/change-password`), `/api/auth/me`.
- `otp/` — Sinh/xác thực OTP lưu trên Redis (TTL 300s, cooldown 60s, tối đa 5 lần sai).
- `user/` — Entities `User`, `Role`, `RoleName` (`ROLE_GUEST`, `ROLE_STAFF`, `ROLE_ADMIN`), `UserStatus`.
- `security/` — `JwtTokenProvider`, `JwtAuthenticationFilter`, `CustomUserPrincipal`, `HotelAccess` (kiểm tra quyền theo phạm vi dữ liệu).
- `inventory/` — Quản lý `Hotel`, `HotelImage`, `RoomType`, `Room`, `Amenity`.
- `availability/` — `RoomAvailability` (khởi tạo 365 ngày) và API tìm phòng trống `/api/availability/search`.
- `booking/` — Giữ chỗ (`hold` 10 phút), `RoomLockService` (Redis lock), `BookingExpirationScheduler` (quét hết hạn mỗi 60s), `walk-in`, `check-in`, `check-out`, `cancel`.
- `payment/` — `PaymentService`, `VNPayGatewayService`, `PaymentTransactionLog`, endpoint tạo thanh toán, return URL và IPN.
- `notification/` — `EmailService` (Thymeleaf templates trong `src/main/resources/templates/`), `ZaloNotificationService` (mặc định giả lập khi `app.zalo.enabled=false`), `NotificationEventListener`, `NotificationLog`.
- `admin/` — Dashboard summary & timeline, quản lý user/staff, danh sách booking và payment cho quản trị/nhân viên.
- `report/` — Báo cáo tỷ lệ lấp đầy (`/api/reports/occupancy`).
- `config/` — `SecurityConfig`, `AsyncConfig` và các `@ConfigurationProperties`.
- `common/` — `BaseEntity`, `GlobalExceptionHandler` và các domain exceptions.
- `src/main/resources/db/migration/` — Flyway migrations (`V1__init.sql` → `V11__add_room_type_is_active.sql`).

### Frontend (`hotel-booking-frontend/src/`)
- `app/` — App Router pages:
  - Public: `/`, `/hotels`, `/hotels/[id]`, `/search`, `/login`, `/register`, `/verify-otp`, `/forgot-password`, `/payment/vnpay-return`
  - Account & Guest booking: `/account/bookings`, `/account/profile`, `/book`, `/book/[id]/payment`
  - Staff: `/staff`, `/staff/bookings`, `/staff/checkin`, `/staff/rooms`, `/staff/walk-in`
  - Admin: `/admin`, `/admin/hotels`, `/admin/room-types`, `/admin/rooms`, `/admin/bookings`, `/admin/payments`, `/admin/users`, `/admin/reports`
  - BFF Route Handlers: `/api/auth/*`, `/api/bookings/*`, `/api/backend/[...path]`
- `middleware.ts` — Điều hướng UX theo role từ cookie `hbs_access_token`.
- `lib/api/` — `client.ts`, `server-client.ts`, `endpoints.ts`, `types.ts`, `route-helpers.ts`.
- `lib/auth/` — `AuthContext.tsx`, `cookies.ts`, `jwt.ts`, `session.ts`.
- `components/` — `Navbar`, `Footer`, `SearchForm`, `RoomTypeCard`, `BookingStatusBadge`, `CountdownTimer`, `Toast`, `LoadingSpinner`, `ConditionalLayout`.

---

## 3. Lệnh build, chạy và kiểm thử

### Backend (chạy từ thư mục gốc `d:\hotel-booking`)
```powershell
# Khởi động PostgreSQL + Redis + Backend bằng Docker Compose
docker compose up -d --build

# Hoặc chỉ bật DB + Redis rồi chạy Spring Boot trực tiếp
docker compose up -d --wait postgres redis
mvn spring-boot:run

# Unit tests
mvn test

# Unit tests + Integration tests (Testcontainers PostgreSQL + Redis, cần Docker)
mvn verify
```

### Frontend (chạy từ `hotel-booking-frontend/`)
```powershell
npm ci
npm run dev
npm run lint
npm run build
```

---

## 4. Quy tắc kỹ thuật bắt buộc (Invariants)

1. **Flyway quản lý schema duy nhất (`spring.jpa.hibernate.ddl-auto=validate`)**:
   - **KHÔNG** chỉnh sửa các file migration đã tồn tại (`V1` → `V11`).
   - Mọi thay đổi schema phải tạo file mới `V<next>__<mo_ta>.sql` trong `src/main/resources/db/migration/`.
2. **Bảo mật & Phân quyền 2 lớp (Role + Data Scope)**:
   - Backend là nguồn chân lý duy nhất cho bảo mật. Frontend `middleware.ts` chỉ mang tính UX (redirect sớm).
   - Mọi endpoint mới phải khai báo `@PreAuthorize` rõ ràng. Với tài nguyên gắn với khách sạn/đơn hàng, bắt buộc kiểm tra phạm vi dữ liệu qua `@hotelAccess` (STAFF chỉ thao tác trên `assignedHotel`, GUEST chỉ thao tác trên booking của chính mình).
   - **KHÔNG** mở lại endpoint `POST /api/bookings/{id}/confirm` (đang bị khóa `@PreAuthorize("denyAll()")`).
3. **Luồng giữ chỗ & Thanh toán VNPay**:
   - Giữ phòng online luôn đi qua `RoomLockService` (Redis) và có thời hạn `hold-duration-minutes` (mặc định 10 phút).
   - Xác nhận thanh toán online **CHỈ** được phép thực hiện trong `PaymentService.handleIpn` sau khi xác thực chữ ký HMAC-SHA512 từ VNPay. `GET /api/payments/vnpay/return` chỉ dùng để hiển thị tạm thời.
4. **Quản lý phiên trên Frontend**:
   - Access token và refresh token được lưu trong cookie `HttpOnly` thông qua Next.js Route Handlers (`/api/auth/*`).
   - **KHÔNG** lưu JWT vào `localStorage` hoặc `sessionStorage`.
5. **Bí mật & Cấu hình môi trường**:
   - Không commit `.env`, mật khẩu DB, `JWT_SECRET`, `GMAIL_APP_PASSWORD`, hoặc `VNPAY_HASH_SECRET`.
   - Khi thêm biến môi trường mới, luôn cập nhật `.env.example` và `application.yml`.
6. **Xử lý lỗi thống nhất**:
   - Backend ném các exception kế thừa `ApiException` để `GlobalExceptionHandler` trả về `ErrorResponse` chuẩn.

---

## 5. Tài liệu tham khảo trong repo

- `README.md` — Hướng dẫn cài đặt, cấu hình và chạy nhanh.
- `hotel-booking-frontend/README.md` — Hướng dẫn riêng cho Next.js frontend.
- `CHECKLIST.md` — Bảng kiểm tra hiện trạng các tính năng đã làm và còn thiếu.
- `SAFE_DEPLOYMENT.md` — Hướng dẫn triển khai an toàn.
- `PERFORMANCE_REPORT.md` — Báo cáo kiểm thử hiệu năng (`performance-test.mjs`).
- `BACKEND_TESTING_AND_LEARNING.md`, `BACKEND_THEORY_GUIDE.md` — Tài liệu học tập và kiểm thử backend.
