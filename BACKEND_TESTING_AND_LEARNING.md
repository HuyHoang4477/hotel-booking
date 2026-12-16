# Backend: kiem thu va lo trinh ly thuyet

## Cập nhật sau sửa lỗi — 29/10/2026

Các phần rà soát bên dưới ghi nhận trạng thái trước sửa. Đã sửa thời hạn JWT (access 30 phút, refresh 7 ngày), `iat`/`exp`, từ chối token cũ thiếu `exp`, bỏ log OTP, escape tên trong email fallback, bỏ payload/chữ ký VNPay khỏi các bản ghi mới, chặn endpoint demo tự xác nhận booking và sửa 4 test Mockito. Đã bổ sung 5 test JWT và Maven Failsafe.

- `mvn test`: **59 test đạt, 0 lỗi, 0 bỏ qua**.
- `mvn verify`: 59 unit test đạt; integration test được phát hiện nhưng không khởi chạy được container vì Testcontainers không tìm thấy Docker environment hợp lệ. Cần Docker hoạt động để xác minh race condition.
- Token cũ không có `exp` bị từ chối: người dùng cần đăng nhập lại.
- Các đề xuất CI, Maven Wrapper và coverage mở rộng bên dưới vẫn còn cần thực hiện. Không xem unit test xanh là chứng nhận toàn bộ backend đã an toàn.

Tai lieu nay duoc lap tu ma nguon hien tai, ngay 2026-10-29. Pham vi la backend Spring Boot trong `src/`; frontend khong nam trong checklist nay.

## 1. Ket qua ra soat: can xu ly truoc

### Loi da xac nhan

| Uu tien | Phat hien | Bang chung | Tac dong | Viec can lam |
|---|---|---|---|---|
| P0 | Access token co han 7 ngay thay vi 30 phut | `JwtTokenProvider.generateAccessToken()` goi `getRefreshTokenExpDays()` | Token bi lo co quyen truy cap lau hon thiet ke | Dung `getAccessTokenExpMinutes()` va `ChronoUnit.MINUTES`; viet `JwtTokenProviderTest` kiem tra han token |
| P0 | JWT khong co claim `exp`, con `iat` lai bang thoi diem het han | `buildToken()` chi goi `issuedAt(expiry)`, khong goi `expiration(expiry)` | Token khong tu het han; timestamp phat hanh sai | Dung `issuedAt(now).expiration(expiry)`; test token qua han bi tu choi |
| P0 | OTP bi ghi ro ra log | `EmailService.sendOtpEmail()` log `OTP Code: {}` | Bat ky ai doc log co the chiem tai khoan | Xoa OTP, email va ho ten khoi log (hoac mask email); test log/kiem tra code review |
| P1 | IPN VNPay co the log/toan bo payload va luu URL thanh toan day du | `PaymentService.handleIpn()` log `params`; `requestPayload(paymentUrl)` | Lo thong tin giao dich/chuky va lam du lieu log nhay cam | Mask `vnp_SecureHash`, chi luu cac truong can audit; dat chinh sach retention |
| P1 | Du lieu `fullName` duoc noi chuoi truc tiep vao HTML fallback | `EmailService.buildOtpFallbackHtml()` | Co nguy co HTML injection trong email | Escape HTML hoac dung Thymeleaf cho ca fallback |
| P1 | Test canh tranh khong duoc Maven chay mac dinh | Test co ten `BookingRaceConditionIT`, `pom.xml` chua co Failsafe | Co the merge code gay overbooking ma CI van xanh | Doi thanh `*Test` hoac cau hinh `maven-failsafe-plugin` voi `mvn verify` |
| P1 | Chua co Maven Wrapper va chua thay CI workflow | Khong co `mvnw`/`mvnw.cmd`; `.github` chi co du lieu cong cu, khong co workflow CI | Moi may/PR co the dung Maven/JDK khac; test khong tu dong chay | Them Maven Wrapper va `.github/workflows/ci.yml` chay unit + integration test |

### Khoang trong kiem thu

- Khong co controller/API test (`MockMvc`/`WebTestClient`): validation, HTTP status, JSON va exception handler chua duoc xac nhan.
- Khong co test cho `JwtTokenProvider`, `JwtAuthenticationFilter`, CORS, phan quyen role, hay truy cap theo so huu du lieu.
- Khong co test cho payment/VNPay: chu ky, so tien, IPN thanh cong/that bai/idempotency.
- Khong co test cho admin, room, room type, report, notification/email/Zalo, repository, Flyway migration hay `GlobalExceptionHandler`.
- Khong co bao cao coverage, quality gate, security/dependency scan hay test production-like trong CI.

## 2. Cach chay test

### Yeu cau

- JDK 21 va Maven 3.9+.
- Docker Desktop dang chay khi chay integration test Testcontainers.
- Tao `.env` tu `.env.example`; khong dung bi mat that trong test.

### Lenh

```powershell
# Unit test hien co (sau khi co quyen ghi target/)
mvn test

# Integration test canh tranh hien tai: phai goi tuong minh vi ten *IT chua duoc Surefire chon
mvn -Dtest=BookingRaceConditionIT test

# Muc tieu sau khi them Maven Failsafe: unit + integration test
mvn verify
```

### Ket qua ra soat trong phien nay

`mvn test` da bat dau build nhung dung o `maven-resources-plugin` vi workspace hien tai chi co quyen doc va Maven khong the ghi `target/classes/application-docker.yml`. Day la gioi han moi truong, **chua phai** ket qua test xanh/do. Can chay lai tren may co quyen ghi (hoac CI) sau khi sua cac P0 o tren.

## 3. Nhung test da co

| Nhom | File | Noi dung dang bao phu |
|---|---|---|
| Auth | `auth/AuthServiceTest.java` | Dang ky, chuan hoa email, email trung, login, tai khoan chua verify/bi khoa, xac thuc va gui lai OTP |
| OTP | `otp/OtpServiceTest.java` | Tao OTP, cooldown, OTP dung/het han/sai va gioi han so lan thu |
| Booking | `booking/service/BookingServiceTest.java` | Hold, kiem tra ngay/so khach, Redis lock, het phong, confirm, cancel, ownership, xem booking |
| Availability | `availability/AvailabilityServiceTest.java` | Date range, tru/hoan kho, thieu inventory, tim phong trong |
| Scheduler | `booking/service/BookingExpirationSchedulerTest.java` | Het han hold, hoan kho, tranh conflict voi booking da confirmed |
| Hotel | `inventory/service/HotelServiceTest.java` | Lay danh sach va tim theo ID |
| Concurrency | `booking/BookingRaceConditionIT.java` | 20 request dong thoi tranh 1 phong, PostgreSQL + Redis qua Testcontainers |

Day la nen tang tot cho luong dat phong, nhung phan lon la Mockito unit test: no khong thay the API, DB migration, security va tich hop that.

## 4. Test plan can bo sung

Danh sach duoi day la checklist de viet test; uu tien theo thu tu P0 -> P2.

### P0 — bao mat, thanh toan va dat phong

- [ ] `JwtTokenProviderTest`: access token dung 30 phut; refresh dung 7 ngay; co `iat` gan hien tai va `exp`; token sai chu ky/het han/type sai bi tu choi.
- [ ] `JwtAuthenticationFilterTest`: header thieu, sai scheme, token sai, access token hop le; refresh token khong duoc dung nhu access token.
- [ ] `SecurityControllerTest` (`@WebMvcTest`): anonymous nhan 401/403 dung; GUEST khong goi API ADMIN; STAFF khong sua tai nguyen ADMIN; GUEST chi xem booking/payment cua minh.
- [ ] `PaymentServiceTest`: chi tao payment cho booking cua chinh guest va con han; reject booking khong `PENDING_PAYMENT`; IPN chu ky sai = `97`; don khong ton tai = `01`; amount sai = `04`; thanh cong confirm dung mot lan; IPN lap lai = `02`; thanh toan that bai dat `FAILED` va xu ly hold theo nghiep vu mong muon.
- [ ] `VNPayGatewayServiceTest`: canonical parameter order, URL encoding va HMAC SHA-512 phai khop vector test cua VNPay; khong log/lưu secret.
- [ ] `BookingRaceConditionIT`: giu test hien co va them truong hop 2 request cung user, 2 ngay giao nhau, cancel/expiration tranh chap voi IPN.

### P1 — API, database va nghiep vu

- [ ] Controller test cho Auth: 400 theo tung field `@Valid`, login sai = 401, register/OTP/refresh response schema.
- [ ] Controller test cho Hotels, RoomTypes, Rooms: GET public; mutation dung role ADMIN/STAFF; CRUD thanh cong, 404, 400 va 403.
- [ ] Controller test cho Booking: hold, confirm, cancel, check-in/out, walk-in, `me`, chi tiet va danh sach staff/admin.
- [ ] Controller test cho Admin va Report: tat ca endpoint chi ADMIN; query param thieu/sai khoang ngay tra 400.
- [ ] `GlobalExceptionHandlerTest`: `ApiException`, validation, unauthenticated (401), forbidden (403), exception bat ngo (500) tra JSON `ErrorResponse` on dinh.
- [ ] `@DataJpaTest` cho repository query: pessimistic lock availability, query booking het han, pagination/sort, unique constraints va soft/inactive data.
- [ ] `FlywayMigrationIT`: khoi dong PostgreSQL trong Testcontainers tu DB rong, ap dung V1..V10, sau do kiem tra schema/index/seed can thiet.
- [ ] `NotificationServiceTest` va `EmailServiceTest`: event chi xu ly AFTER_COMMIT; SENT/FAILED log dung; template render dung; OTP/secret khong vao log; fallback escape HTML.
- [ ] `RoomTypeServiceTest`, `RoomServiceTest`, `AdminUserServiceTest`, `AdminDashboardServiceTest`, `ReportServiceTest` cho happy path, not found, validation nghiep vu va phan quyen.

### P2 — kha nang van hanh va do tin cay

- [ ] Test CORS: origin cho phep/khong cho phep, preflight, credentials.
- [ ] Test Actuator: health khong lo secret; metrics/prometheus chi mo qua mang noi bo hay co auth phu hop.
- [ ] Test recovery: Redis/SMTP/VNPay timeout, retry theo chinh sach, queue full cua `mailExecutor`.
- [ ] Contract test API giua Next.js va backend (OpenAPI hoac Spring Cloud Contract).
- [ ] Load test (k6/JMeter/Gatling): search availability, hold, IPN; theo doi p95 latency, error rate va khong overbook.
- [ ] Security scan: OWASP Dependency-Check/Dependabot, secret scan, SAST; them trong CI.

## 5. Cau truc test nen dung

| Lop test | Cong cu | Muc dich | Vi du |
|---|---|---|---|
| Unit | JUnit 5, Mockito, AssertJ | Logic nhanh, co lap dependency | `BookingServiceTest` |
| Slice web | `@WebMvcTest`, MockMvc, Spring Security Test | HTTP, validation, security, JSON | `BookingControllerTest` |
| Slice data | `@DataJpaTest` | Query JPA, lock, constraint | `RoomAvailabilityRepositoryTest` |
| Integration | `@SpringBootTest`, Testcontainers | Spring + PostgreSQL + Redis + Flyway | `BookingRaceConditionIT` |
| End-to-end | Docker Compose + k6/Postman/Newman | Luong user va dich vu ngoai | register -> hold -> pay -> IPN |

Quy tac dat ten: `*Test` cho unit/slice; `*IT` cho integration va cau hinh Maven Failsafe. Khong mock DB/Redis o test can chung minh transaction, pessimistic lock hay race condition.

## 6. Backend dang dung gi va can hoc theo thu tu

### Nen tang

| Thanh phan | Dang dung trong du an | Ly thuyet can hoc |
|---|---|---|
| Java 21 | Ngon ngu backend | OOP, collections, exception, record, Stream, `java.time`, concurrency, virtual threads (de biet, chua thay su dung) |
| Maven | `pom.xml`, dependency/build lifecycle | dependency scope, BOM, lifecycle `test`/`verify`, Surefire vs Failsafe, Wrapper, profile |
| Spring Boot 3.3 | Application, auto-configuration, starter | IoC/DI, bean lifecycle, configuration properties, profile, actuator |
| Spring MVC | Controller REST, DTO, validation | HTTP, REST, request/response, status code, JSON/Jackson, `@Valid`, exception advice |
| Lombok | Entity/DTO | generated getter/builder, can hieu code generated de debug |

### Du lieu va transaction

| Thanh phan | Dang dung trong du an | Ly thuyet can hoc |
|---|---|---|
| PostgreSQL 16 | Database chinh | SQL, index, constraint, transaction isolation, lock, EXPLAIN |
| Spring Data JPA / Hibernate | Entity, repository, `@Transactional` | ORM, mapping, lazy/eager loading, N+1, dirty checking, transaction propagation/rollback |
| Flyway | `db/migration/V1..V10` | migration bat bien, versioning schema, rollback strategy, seed data |
| Redis | OTP va soft lock dat phong | TTL, key design, atomicity, distributed lock, failure modes |
| Pessimistic locking | availability repository/service | race condition, `SELECT ... FOR UPDATE`, deadlock, idempotency |

### Bao mat va xac thuc

| Thanh phan | Dang dung trong du an | Ly thuyet can hoc |
|---|---|---|
| Spring Security | filter chain, method security, RBAC | authentication vs authorization, 401 vs 403, SecurityContext, CORS, CSRF va stateless API |
| JWT / JJWT | access/refresh token HMAC | claims `iat`/`exp`, signing/verification, key rotation, revocation, token theft, refresh-token rotation |
| BCrypt | hash password | salt, adaptive work factor, khong bao gio luu plain text |
| Bean Validation | `jakarta.validation` | constraint annotation, validation o boundary va business-rule validation |

### Tich hop va xu ly bat dong bo

| Thanh phan | Dang dung trong du an | Ly thuyet can hoc |
|---|---|---|
| VNPay Sandbox | create payment, return URL, IPN | HMAC, canonicalization, server-to-server callback, amount verification, idempotency; tin IPN, khong tin browser return |
| JavaMail/Gmail SMTP | Gui OTP va email booking | SMTP, app password, retry, deliverability, PII/secrets trong log |
| Thymeleaf | Email template HTML | template rendering va output escaping/XSS |
| Spring events | `@TransactionalEventListener(AFTER_COMMIT)` | event-driven design, transaction boundary, at-least-once delivery, outbox pattern |
| `@Async` + executor | Mail executor | thread pool sizing, backpressure, exception handling, context propagation |
| Zalo ZNS | Notification channel tuy chon | external API, timeout/retry, idempotency, audit log |
| `@Scheduled` | Het han booking hold | fixed delay vs fixed rate, idempotency, multi-instance scheduling lock |

### Van hanh

| Thanh phan | Dang dung trong du an | Ly thuyet can hoc |
|---|---|---|
| Docker / Compose | PostgreSQL, Redis, app | container image, env var, healthcheck, volume, network, secret injection |
| Spring Actuator | health, info, metrics, prometheus | liveness/readiness, observability, metric cardinality, endpoint exposure |
| SLF4J logging | log application | structured log, log level, redaction, PII/secrets, correlation ID |
| Testcontainers | PostgreSQL + Redis integration test | disposable infrastructure, reproducible test, Docker requirement |

## 7. Lo trinh hoc thuc hanh goi y

1. HTTP/REST, Spring MVC, DTO/validation va global exception.
2. SQL/PostgreSQL, JPA/Hibernate va `@Transactional`.
3. JUnit/Mockito, sau do MockMvc va Testcontainers.
4. Spring Security, BCrypt, JWT (sua va test hai loi P0 truoc).
5. Redis, lock, transaction isolation va race condition (doc va chay `BookingRaceConditionIT`).
6. VNPay/IPN, HMAC, idempotency va event `AFTER_COMMIT`.
7. Docker, Actuator, logging, CI/CD, coverage va security scan.

Moi chu de nen ket thuc bang mot pull request nho: viet test fail truoc, sua code de pass, sau do them test regression vao CI.

## 8. Definition of Done cho backend

- [ ] Sua 3 van de P0 va co regression test.
- [ ] `mvn test` xanh; `mvn verify` chay ca `*IT` xanh voi Docker.
- [ ] Controller/security/payment/Flyway co test P1.
- [ ] Coverage gate duoc thong nhat (uu tien business/security/payment; khong chi chase %).
- [ ] CI chay build, unit test, integration test, migration va security scan tren moi PR.
- [ ] Production configuration khong co default secret, khong log OTP/token/chuky, va Actuator duoc bao ve phu hop.
