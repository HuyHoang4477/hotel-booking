# GEMINI.md — Hướng dẫn cho Gemini / Antigravity

> Đọc và tuân thủ toàn bộ quy ước kiến trúc, lệnh build/test và invariants trong [`AGENTS.md`](./AGENTS.md) trước khi thực hiện thay đổi.

---

## 1. Phong cách làm việc & Giao tiếp

- **Ngôn ngữ**: Trả lời ngắn gọn, rõ ràng bằng **tiếng Việt** khi người dùng trao đổi bằng tiếng Việt. Tên class, method, biến, endpoint và commit tuân theo **tiếng Anh** chuẩn của codebase hiện tại.
- **Ưu tiên đọc trước khi sửa**: Luôn kiểm tra controller, service, entity, Flyway migration và frontend `endpoints.ts` / `types.ts` liên quan trước khi đề xuất hoặc viết code.
- **Giữ thay đổi tối giản, đúng phạm vi**: Không tự ý refactor hàng loạt file ngoài yêu cầu; giữ nguyên convention của dự án (Lombok/constructor injection ở backend, Tailwind + App Router ở frontend).

---

## 2. Nguyên tắc an toàn đặc biệt cho dự án này

1. **Không phá vỡ Flyway**: Không bao giờ sửa file `V1`–`V11`. Mọi thay đổi bảng/cột phải thêm migration mới và khớp với JPA Entity (`ddl-auto: validate`).
2. **Không làm yếu bảo mật**:
   - Không thêm `permitAll()` tùy tiện trong `SecurityConfig.java`.
   - Không bỏ qua `@hotelAccess` đối với quyền `STAFF` và `GUEST`.
   - Không kích hoạt lại `POST /api/bookings/{id}/confirm`.
   - Không để frontend lưu JWT ở `localStorage` hay lộ secret qua `NEXT_PUBLIC_*`.
3. **Đồng bộ Backend ↔ Frontend**:
   - Khi sửa DTO response/request ở Spring Boot, kiểm tra và cập nhật tương ứng trong `hotel-booking-frontend/src/lib/api/types.ts`, `endpoints.ts` và các Route Handler trong `src/app/api/`.
   - Khi thêm trang mới cần đăng nhập, cập nhật `ROUTE_RULES` và `config.matcher` trong `hotel-booking-frontend/src/middleware.ts`.

---

## 3. Quy trình kiểm chứng trước khi hoàn tất tác vụ

- **Khi thay đổi Backend (`src/`)**:
  - Chạy `mvn test` để đảm bảo unit tests và `SecurityRegressionTest` pass.
  - Nếu sửa logic concurrency, booking lock hoặc Flyway migration, chạy thêm `mvn verify` (khi Docker đang chạy) để kiểm tra `BookingRaceConditionIT`.
- **Khi thay đổi Frontend (`hotel-booking-frontend/`)**:
  - Chạy `npm run lint` và `npm run build` trong thư mục `hotel-booking-frontend` để đảm bảo không lỗi TypeScript/ESLint/Next build.
- **Cập nhật trạng thái**:
  - Khi hoàn thành tính năng mới hoặc xử lý mục tồn đọng, cập nhật tương ứng trong [`CHECKLIST.md`](./CHECKLIST.md).
