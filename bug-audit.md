# BUG AUDIT REPORT — Hotel Booking System

> Báo cáo kiểm toán lỗi mã nguồn toàn hệ thống (**Spring Boot 3.3 / Java 21**, **PostgreSQL / Flyway**, **Redis**, **VNPay**, **Next.js 14 / TypeScript**).
> Mọi phát hiện dưới đây đều được đối chiếu trực tiếp từ mã nguồn kèm đường dẫn file, nguyên nhân gốc rễ, hướng sửa theo đúng yêu cầu nghiệp vụ và **trạng thái khắc phục thực tế**.

---

## Tóm tắt tổng quan

| Mức độ | Số lượng | Đã sửa | Trọng tâm rủi ro |
| --- | :---: | :---: | --- |
| **CRITICAL** | 3 | **3 / 3** | Mất xác thực JWT do `LazyInitializationException`, mất tiền giao dịch VNPay khi hold hết hạn, lỗi hoàn kho / kẹt booking qua nửa đêm |
| **HIGH** | 9 | **9 / 9** | Không xóa hạng phòng (hiển thị **Hết phòng**), không xóa khách sạn (chỉ **Khóa / Mở khóa**), lỗi cookie `Secure` trên Docker HTTP, Open Redirect, Refresh token không chạy, kẹt màn hình `/staff/*`, lệch enum `UserStatus`, kẹt Redis lock, race condition OTP |
| **MEDIUM** | 12 | **12 / 12** | Sai giá/số lượng khi đặt > 1 phòng, bảo trì phòng không trừ kho, trùng email khác hoa/thường nổ 500, `Enum.valueOf` nổ 500, Admin tự khóa mình, crash `SearchForm`, sai `guestCount`, âm tiền trên `/book`, lệch doanh thu Walk-in, lộ `/actuator/health`, thiếu CSRF một số BFF route, UI nuốt lỗi |
| **LOW** | 5 | **5 / 5** | N+1 queries, lệch validation `phone`, claim JWT `hid` không tồn tại, `getBytes()` thiếu UTF-8, tiểu tiết UX trên `verify-otp` & `admin/reports` |
| **Tổng cộng** | **29** | **29 / 29 (100%)** | Đã xác minh: Backend `mvn test` (**113/113 pass**, 15 test suites), Frontend `npm run lint` & `npm run build` (**pass**) |

> **Lưu ý triển khai:** Bản sửa có thêm migration Flyway mới `src/main/resources/db/migration/V11__add_room_type_is_active.sql` (thêm `room_type.is_active` và `booking.room_count`). Flyway sẽ tự động áp dụng khi khởi động lại Spring Boot Backend; không chỉnh sửa bất kỳ file nào trong `V1`–`V10`.

---

## 1. CRITICAL — Lỗi nghiêm trọng (3/3 đã sửa)

### [BUG-001] `LazyInitializationException` bị nuốt trong `JwtAuthenticationFilter` — ✅ ĐÃ SỬA
- **Vị trí:**
  - `src/main/java/com/hotel/booking/security/CustomUserDetailsService.java`
  - `src/main/java/com/hotel/booking/user/repository/UserRepository.java`
  - `src/main/java/com/hotel/booking/security/JwtAuthenticationFilter.java`
- **Nguyên nhân:** `User.role` và `User.assignedHotel` khai báo `FetchType.LAZY`, trong khi `CustomUserDetailsService` gọi `findByEmail()` không `JOIN FETCH` ở tầng Servlet Filter trước khi Hibernate Session được mở, khiến `userDetails.getAuthorities()` ném `LazyInitializationException` và bị `catch (Exception e)` nuốt im lặng.
- **Đã khắc phục:** Bổ sung query `findByEmailWithDetails(email)` dùng `JOIN FETCH u.role LEFT JOIN FETCH u.assignedHotel` trong `UserRepository`, sử dụng trong `CustomUserDetailsService`, và ghi log SLF4J phân tách `InvalidTokenException` (`debug`) với lỗi hệ thống (`warn`) trong `JwtAuthenticationFilter`.

---

### [BUG-002] Lệch thời hạn giữ phòng (10 phút) < thời hạn VNPay (15 phút) và rollback mất giao dịch khi IPN đến muộn — ✅ ĐÃ SỬA
- **Vị trí:**
  - `src/main/resources/application.yml` (`app.vnpay.expire-minutes`)
  - `src/main/java/com/hotel/booking/payment/service/VNPayGatewayService.java`
  - `src/main/java/com/hotel/booking/payment/service/PaymentService.java`
- **Nguyên nhân:** Link VNPay hết hạn sau 15 phút trong khi hold phòng chỉ 10 phút; nếu khách thanh toán ở phút 11–15, `bookingService.confirm()` ném `InvalidBookingStateException` làm `TransactionTemplate` rollback sạch bản ghi `Payment=SUCCESS` lẫn `PaymentTransactionLog`.
- **Đã khắc phục:**
  1. Giảm `app.vnpay.expire-minutes` xuống `10` và cập nhật `VNPayGatewayService.buildPaymentUrl(..., Instant holdExpiresAt)` giới hạn `vnp_ExpireDate` (theo `Asia/Ho_Chi_Minh`) không bao giờ vượt quá `booking.holdExpiresAt`.
  2. Trong `PaymentService.processIpn()`: nếu VNPay đã trừ tiền thành công (`vnp_ResponseCode=00`) nhưng `bookingService.confirm()` ném `InvalidBookingStateException`, hệ thống **giữ nguyên** `Payment=SUCCESS`, lưu log `PAID_AFTER_EXPIRE` vào `PaymentTransactionLog` kèm log `ERROR` đối soát và trả VNPay `RspCode=00`. Đồng thời cấu hình `@Transactional(noRollbackFor = InvalidBookingStateException.class)` trên `BookingService.confirm()` để ngoại lệ này không đánh dấu `rollbackOnly` lên outer transaction của `PaymentService`. Đã bổ sung unit test trong `PaymentServiceTest` và `BookingServiceTest`.

---

### [BUG-003] `AvailabilityService.release()` cấm `checkIn < today` làm kẹt Scheduler và không thể huỷ đơn qua nửa đêm — ✅ ĐÃ SỬA
- **Vị trí:**
  - `src/main/java/com/hotel/booking/availability/service/AvailabilityService.java`
  - `src/main/java/com/hotel/booking/booking/service/BookingService.java`
  - `src/main/java/com/hotel/booking/booking/service/BookingExpirationScheduler.java`
- **Nguyên nhân:** `release()` gọi chung `validateDateRange()` vốn cấm `checkIn < LocalDate.now()` và dùng timezone mặc định JVM thay vì `Asia/Ho_Chi_Minh`.
- **Đã khắc phục:** Thống nhất `BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh")` trong `AvailabilityService`; `release()` không còn cấm `checkIn < today` mà chỉ hoàn kho cho các đêm từ `max(checkIn, today)` đến `checkOut` (an toàn bỏ qua nếu toàn bộ kỳ lưu trú đã ở quá khứ). Đã bổ sung unit test trong `AvailabilityServiceTest`.

---

## 2. HIGH — Lỗi chức năng chính, lỗi 500 & bảo mật (9/9 đã sửa)

### [BUG-004] `DELETE /api/room-types/{id}` luôn trả về `500 Internal Server Error` — ✅ ĐÃ SỬA (KHÔNG xóa, hiển thị "Hết phòng")
- **Vị trí:**
  - `src/main/resources/db/migration/V11__add_room_type_is_active.sql`
  - `src/main/java/com/hotel/booking/inventory/entity/RoomType.java`, `RoomTypeService.java`, `RoomTypeController.java`
  - `src/main/java/com/hotel/booking/availability/service/AvailabilityService.java`, `BookingService.java`
  - `src/main/java/com/hotel/booking/common/exception/GlobalExceptionHandler.java`
  - `hotel-booking-frontend/src/app/admin/room-types/page.tsx`, `search/page.tsx`, `hotels/[id]/page.tsx`, `components/RoomTypeCard.tsx`
- **Đã khắc phục (theo đúng yêu cầu nghiệp vụ — KHÔNG xóa hạng phòng, hiển thị "Hết phòng"):**
  - Thêm cột `room_type.is_active BOOLEAN NOT NULL DEFAULT TRUE` qua migration `V11__add_room_type_is_active.sql`.
  - `RoomTypeService.delete()` không xóa bản ghi mà đặt `active = false`; bổ sung `PATCH /api/room-types/{id}/toggle-active` và trường `active` khi cập nhật.
  - Hạng phòng đang ngừng bán (`active = false`) hoặc hết tồn kho vẫn hiển thị trên `/search` và `/hotels/[id]` với trạng thái **"Hết phòng"** (`availableRooms = 0`, vô hiệu hóa nút đặt), chặn tuyệt đối `hold()` / `walkIn()` ở `BookingService`.
  - Trên `/admin/room-types`: đổi nút thành **"Đóng bán" / "Mở bán"**, hiển thị badge **"Hết phòng"** khi đóng bán và checkbox trạng thái trong modal Sửa.
  - Bổ sung `@ExceptionHandler(DataIntegrityViolationException.class)` trả `409 Conflict` trong `GlobalExceptionHandler` và bộ test mới `RoomTypeServiceTest`.

---

### [BUG-005] Khách sạn bị khóa (`active = false`) vẫn đặt được phòng và chưa có giao diện Khóa / Mở khóa rõ ràng — ✅ ĐÃ SỬA (KHÔNG xóa, chỉ Khóa / Mở khóa)
- **Vị trí:**
  - `src/main/java/com/hotel/booking/inventory/entity/Hotel.java`, `HotelService.java`, `HotelController.java`
  - `src/main/java/com/hotel/booking/availability/service/AvailabilityService.java`, `BookingService.java`
  - `hotel-booking-frontend/src/app/admin/hotels/page.tsx`, `hotels/page.tsx`, `hotels/[id]/page.tsx`
- **Đã khắc phục (theo đúng yêu cầu nghiệp vụ — KHÔNG xóa khách sạn, chỉ khóa / mở khóa):**
  - Bổ sung `HotelService.toggleActive()` và endpoint `PATCH /api/hotels/{id}/toggle-active` (không xóa bản ghi khách sạn).
  - Trên `/admin/hotels`: đổi nút "Xóa" thành **"Khóa" / "Mở khóa"** kèm checkbox trạng thái `active` trong modal Sửa.
  - Khách sạn bị khóa (`active = false`) vẫn hiển thị kèm nhãn **"Tạm khóa"** trên `/hotels` và `/hotels/[id]`, mọi hạng phòng trực thuộc hiển thị **"Hết phòng"** (`availableRooms = 0`), bổ sung cờ `hotelActive` vào `RoomTypeResponse` để `/book` và `/staff/walk-in` khóa thao tác đặt trực tiếp, và chặn tuyệt đối `hold()` / `walkIn()` ở `BookingService`. Đã bổ sung unit test trong `HotelServiceTest`, `AvailabilityServiceTest`, `BookingServiceTest`.

---

### [BUG-006] Cookie `Secure` buộc theo `NODE_ENV=production` làm hỏng đăng nhập khi chạy Docker trên HTTP — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/lib/auth/cookies.ts`, `docker-compose.yml`, `.env.example`
- **Đã khắc phục:** Chuyển điều kiện sang `secure: process.env.COOKIE_SECURE === "true"`, cấu hình mặc định `COOKIE_SECURE: ${COOKIE_SECURE:-false}` trong `docker-compose.yml` và ghi chú trong `.env.example` để bật `true` khi triển khai HTTPS production.

---

### [BUG-007] Lỗ hổng Open Redirect tại `/login?redirectTo=...` — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/app/login/page.tsx`
- **Đã khắc phục:** Kiểm tra đường dẫn chuyển hướng nội bộ hợp lệ (`rawRedirect.startsWith("/") && !rawRedirect.startsWith("//") && !rawRedirect.startsWith("/\\")`), fallback an toàn về `"/"`.

---

### [BUG-008] Cơ chế Refresh Token bị "chết" — người dùng luôn bị đăng xuất sau 30 phút — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/lib/auth/cookies.ts`, `src/middleware.ts`, `src/app/api/auth/me/route.ts`, `src/app/api/backend/[...path]/route.ts`, `src/app/api/bookings/me/route.ts`, `src/app/api/bookings/hold/route.ts`, `src/app/api/bookings/[id]/route.ts`
- **Đã khắc phục:** Xây dựng `refreshAccessToken()`, `ensureAccessToken()` và `withAccessTokenRetry()` trong `cookies.ts` tự động xoay vòng cặp cookie `HttpOnly` khi access token hết hạn hoặc backend trả `401` (retry 1 lần trên toàn bộ route `auth/me`, `backend/[...path]`, `bookings/*`); cập nhật `middleware.ts` cho phép request đi qua khi `hbs_refresh_token` vẫn còn hạn.

---

### [BUG-009] Toàn bộ trang `/staff/*` kẹt Skeleton Loading vô hạn khi `ADMIN` hoặc `STAFF` chưa gán khách sạn truy cập — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/app/staff/page.tsx`, `staff/bookings/page.tsx`, `staff/checkin/page.tsx`, `staff/rooms/page.tsx`, `staff/walk-in/page.tsx`
- **Đã khắc phục:** Đợi `authLoading` từ `useAuth()`; hiển thị bộ chọn khách sạn cho `ROLE_ADMIN` và thông báo rõ ràng khi tài khoản `ROLE_STAFF` chưa được phân công khách sạn (không còn kẹt skeleton).

---

### [BUG-010] Sai lệch Enum `UserStatus` (`UNVERIFIED` vs `PENDING_VERIFICATION`) trên trang Quản lý người dùng — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/lib/api/types.ts`, `hotel-booking-frontend/src/app/admin/users/page.tsx`
- **Đã khắc phục:** Đồng bộ giá trị `"UNVERIFIED"` khớp hoàn toàn với Backend `UserStatus.java`.

---

### [BUG-011] Redis Soft-Lock không được giải phóng khi DB `save()` hoặc commit rollback trong `BookingService.hold()` — ✅ ĐÃ SỬA
- **Vị trí:** `src/main/java/com/hotel/booking/booking/service/BookingService.java`
- **Đã khắc phục:** Đăng ký `TransactionSynchronizationManager.registerSynchronization` (`afterCompletion` khi `status != STATUS_COMMITTED`) kết hợp khối `catch (RuntimeException ex)` bọc toàn bộ thân hàm sau `tryAcquire()` để luôn nhả Redis lock nếu xảy ra lỗi hoặc rollback. Đã bổ sung unit test trong `BookingServiceTest`.

---

### [BUG-012] Race condition (TOCTOU) trong `OtpService.verify()` cho phép vượt giới hạn `maxAttempts = 5` — ✅ ĐÃ SỬA
- **Vị trí:** `src/main/java/com/hotel/booking/otp/OtpService.java`
- **Đã khắc phục:** Thay thế luồng đọc-tăng-ghi bằng Redis Lua Script nguyên tử (`VERIFY_OTP_SCRIPT`) để kiểm tra mã OTP, tăng `attempts` và tự động hủy key khi vượt `maxAttempts` trong 1 thao tác atomic duy nhất; dùng `setIfAbsent` nguyên tử cho cooldown trong `generate()`. Đã cập nhật unit test trong `OtpServiceTest`.

---

## 3. MEDIUM — Lỗi nghiệp vụ, Validation, Cấu hình & Xử lý lỗi (12/12 đã sửa)

### [BUG-013] Đặt nhiều phòng (`rooms > 1`) tính sai `totalPrice` và luôn chỉ giữ 1 phòng — ✅ ĐÃ SỬA
- **Vị trí:** `V11__add_room_type_is_active.sql`, `Booking.java`, `HoldBookingRequest.java`, `BookingResponse.java`, `AvailabilityService.java`, `BookingService.java`, `BookingExpirationScheduler.java`, `RoomTypeCard.tsx`, `book/page.tsx`
- **Đã khắc phục:** Bổ sung cột `booking.room_count` (`DEFAULT 1`), hỗ trợ đầy đủ `roomCount` (`1..10`) xuyên suốt tìm kiếm (`totalPrice * roomsRequested`), giữ chỗ (`reserve(..., roomCount)`), walk-in, hủy đơn & hết hạn (`release(..., booking.getRoomCount())`) và UI `/search` → `/book`.

---

### [BUG-014] Đổi trạng thái phòng sang `MAINTENANCE` không trừ tồn kho bán (`RoomAvailability`) — ✅ ĐÃ SỬA
- **Vị trí:** `RoomRepository.java`, `AvailabilityService.java`, `RoomService.java`
- **Đã khắc phục:** Bổ sung `countByRoomTypeIdAndStatusNot(roomTypeId, RoomStatus.MAINTENANCE)`, sử dụng trong `syncCapacityForRoomType()` và tự động đồng bộ lại tồn kho khi `RoomService.updateStatus()` chuyển phòng vào/ra trạng thái `MAINTENANCE`.

---

### [BUG-015] `AdminUserService.createStaff()` kiểm tra trùng email trước khi chuẩn hóa chữ thường/khoảng trắng — ✅ ĐÃ SỬA
- **Vị trí:** `src/main/java/com/hotel/booking/admin/service/AdminUserService.java`
- **Đã khắc phục:** Chuẩn hóa `email = request.getEmail().trim().toLowerCase()` ngay trước `existsByEmail(email)`. Đã thêm unit test trong `AdminUserServiceTest`.

---

### [BUG-016] `Enum.valueOf()` không bắt `IllegalArgumentException` gây lỗi `500` ở 2 Controller — ✅ ĐÃ SỬA
- **Vị trí:** `AdminUserController.java`, `RoomController.java`
- **Đã khắc phục:** Bắt `IllegalArgumentException` cho `RoleName.valueOf()` và `RoomStatus.valueOf()`, ném `ResponseStatusException(HttpStatus.BAD_REQUEST, ...)` và được `GlobalExceptionHandler.handleStatus()` chuẩn hóa trả `400 Bad Request`.

---

### [BUG-017] Thiếu ràng buộc nghiệp vụ trong `AdminUserService.toggleLock()` và `assignHotel()` — ✅ ĐÃ SỬA
- **Vị trí:** `AdminUserService.java`, `AdminUserController.java`, `AssignHotelRequest.java`
- **Đã khắc phục:** Truyền `currentAdminId` vào `toggleLock()` để chặn Admin tự khóa chính mình; chỉ cho phép `assignHotel()` với tài khoản `ROLE_STAFF` và dùng DTO `AssignHotelRequest`. Đã thêm unit test trong `AdminUserServiceTest`.

---

### [BUG-018] `SearchForm.tsx` bị crash `RangeError` khi xóa trắng ô ngày và lệch múi giờ UTC — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/components/SearchForm.tsx`, `hotel-booking-frontend/src/app/hotels/[id]/page.tsx`
- **Đã khắc phục:** Sử dụng helper `formatLocalDate()` theo giờ địa phương, kiểm tra giá trị ngày hợp lệ trước khi tính `nextDay` để tránh `RangeError`, và truyền ngày mặc định hợp lệ từ trang `/hotels/[id]`.

---

### [BUG-019] `RoomTypeCard.tsx` bỏ qua số khách đã tìm kiếm, luôn đặt `guestCount = standardOccupancy` — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/components/RoomTypeCard.tsx`, `hotel-booking-frontend/src/app/search/page.tsx`
- **Đã khắc phục:** Truyền prop `guests` (và `rooms`) từ `search/page.tsx` xuống `RoomTypeCard` và đưa chính xác vào `bookUrl`.

---

### [BUG-020] Trang `/book` hiển thị số đêm âm và tổng tiền âm nếu ngày trên URL không hợp lệ — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/app/book/page.tsx`
- **Đã khắc phục:** Kiểm tra `nights > 0 && Number.isFinite(nights)` và chặn form đặt phòng khi ngày không hợp lệ hoặc hạng phòng/khách sạn đang đóng bán.

---

### [BUG-021] Booking Walk-in không tạo `Payment (CASH)` và không gửi email xác nhận — ✅ ĐÃ SỬA
- **Vị trí:** `src/main/java/com/hotel/booking/booking/service/BookingService.java`
- **Đã khắc phục:** `walkIn()` tạo bản ghi `Payment` (`method=CASH`, `status=SUCCESS`, `paidAt=Instant.now()`) và phát `BookingConfirmedEvent`. Đã kiểm chứng qua `BookingServiceTest`.

---

### [BUG-022] Lộ thông tin hạ tầng ở `/actuator/health/**` và hardcoded fallback `JWT_SECRET` — ✅ ĐÃ SỬA
- **Vị trí:** `src/main/resources/application.yml`, `src/main/java/com/hotel/booking/security/JwtTokenProvider.java`
- **Đã khắc phục:** Đổi `management.endpoint.health.show-details` thành `when-authorized` và bổ sung cảnh báo khởi động nổi bật trong `JwtTokenProvider` nếu phát hiện đang dùng `JWT_SECRET` mặc định.

---

### [BUG-023] Thiếu kiểm tra CSRF (`Origin`) ở một số BFF Route và thiếu validate `params.id` — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/lib/api/route-helpers.ts`, `api/auth/*`, `api/bookings/*`, `api/backend/[...path]/route.ts`
- **Đã khắc phục:** Tách helper `checkSameOrigin(request)` dùng chung cho mọi Route Handler ghi dữ liệu (`POST`/`PUT`/`PATCH`/`DELETE` gồm `api/auth/login`, `logout`, `refresh`, `register`, `otp/send`, `otp/verify`, `api/bookings/*`, `api/backend/[...path]`) và validate `Number.isSafeInteger(id) && id > 0` tại `api/bookings/[id]/route.ts`.

---

### [BUG-024] Các trang Admin/Staff nuốt lỗi hoặc thiếu `try/catch` khi gọi API ghi dữ liệu — ✅ ĐÃ SỬA
- **Vị trí:** `admin/hotels`, `admin/room-types`, `admin/users`, `admin/rooms`, `admin/bookings`, `admin/reports`, `staff/page`, `staff/bookings`, `staff/checkin`, `staff/rooms`, `staff/walk-in`
- **Đã khắc phục:** Bọc `try/catch` (và `.catch()` cho các `useEffect` fetch) đầy đủ và hiển thị thông báo lỗi/thành công rõ ràng qua `useToast()`.

---

## 4. LOW — Hiệu năng, Nhất quán & Tiểu tiết UX (5/5 đã sửa)

### [BUG-025] Vấn đề N+1 Queries ở một số endpoint đọc danh sách — ✅ ĐÃ SỬA
- **Vị trí:** `BookingRepository.java`, `PaymentRepository.java`, `RoomTypeRepository.java`, `AdminPaymentController.java`, `AvailabilityService.java`, `RoomTypeService.java`, `AuthService.java`
- **Đã khắc phục:** Bổ sung `JOIN FETCH` trên `BookingRepository.findByUserIdOrderByCreateAtDesc`, `PaymentRepository.findAllWithBooking()`, `RoomTypeRepository.findByHotelId` & `findAllWithHotel()`; gộp truy vấn tồn kho trong `AvailabilityService.search()` bằng `findByRoomTypeIdInAndDateBetweenOrderByDate`; bổ sung `@Transactional(readOnly = true)` cho `AuthService.login()` & `refresh()`.

---

### [BUG-026] Không nhất quán giới hạn & regex trường `phone` giữa Entity, DTO và DB — ✅ ĐÃ SỬA
- **Vị trí:** `User.java`, `RegisterRequest.java`, `CreateStaffRequest.java`
- **Đã khắc phục:** Thống nhất `@Column(name = "phone", length = 20)` trên `User.java`, sửa regex `RegisterRequest` thành `^$|^[0-9+ ]{8,15}$` và đồng bộ `@Pattern` / `@Size` trên `CreateStaffRequest`.

---

### [BUG-027] `getSession()` đọc claim `hid` không có trong JWT & `AuthResponse` thiếu `assignedHotelId` — ✅ ĐÃ SỬA
- **Vị trí:** `AuthResponse.java`, `AuthService.java`, `hotel-booking-frontend/src/lib/auth/jwt.ts`, `session.ts`, `api/auth/login/route.ts`, `api/auth/refresh/route.ts`
- **Đã khắc phục:** Bổ sung `assignedHotelId` vào `AuthResponse` (Backend trả về và BFF chuyển tiếp đầy đủ) và dọn bỏ claim `hid` / field `assignedHotelId` không tồn tại khỏi `jwt.ts` và `SessionUser` trong `session.ts`.

---

### [BUG-028] `JwtTokenProvider` gọi `getBytes()` không chỉ định `StandardCharsets.UTF_8` — ✅ ĐÃ SỬA
- **Vị trí:** `src/main/java/com/hotel/booking/security/JwtTokenProvider.java`
- **Đã khắc phục:** Đổi sang `jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8)`.

---

### [BUG-029] Tiểu tiết UX trên `/verify-otp` và `/admin/reports` — ✅ ĐÃ SỬA
- **Vị trí:** `hotel-booking-frontend/src/app/verify-otp/page.tsx`, `hotel-booking-frontend/src/app/admin/reports/page.tsx`
- **Đã khắc phục:** Hiển thị thông báo lỗi cụ thể khi gửi lại OTP thất bại (cooldown/429) trên `/verify-otp`, và đặt khoảng ngày mặc định ở `/admin/reports` từ đầu tháng hiện tại đến +30 ngày.
