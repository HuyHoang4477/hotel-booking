# Giáo trình backend — Hotel Booking System

Ngày biên soạn: 29/10/2026. Phạm vi: backend Java của repository này, không bao gồm React/Next.js.

“Tất cả” ở đây là các nền tảng và cơ chế cần hiểu để giải thích, vận hành và phát triển backend hiện tại; không phải toàn bộ ngành backend. Ví dụ code/SQL mang tính minh họa nếu không được ghi là trích từ dự án.

## Mục lục

1. [Cách học và bản đồ hệ thống](#1-cách-học-và-bản-đồ-hệ-thống)
2. [Java cốt lõi](#2-java-cốt-lõi)
3. [OOP, SOLID và thiết kế lớp](#3-oop-solid-và-thiết-kế-lớp)
4. [Maven và dependency](#4-maven-và-dependency)
5. [Spring Boot, IoC và DI](#5-spring-boot-ioc-và-di)
6. [HTTP, REST và Spring MVC](#6-http-rest-và-spring-mvc)
7. [Validation và xử lý lỗi](#7-validation-và-xử-lý-lỗi)
8. [PostgreSQL và mô hình dữ liệu](#8-postgresql-và-mô-hình-dữ-liệu)
9. [JPA, Hibernate và repository](#9-jpa-hibernate-và-repository)
10. [Transaction và Spring proxy](#10-transaction-và-spring-proxy)
11. [Concurrency và chống overbooking](#11-concurrency-và-chống-overbooking)
12. [Redis, TTL, OTP và soft-lock](#12-redis-ttl-otp-và-soft-lock)
13. [Spring Security, JWT và phân quyền](#13-spring-security-jwt-và-phân-quyền)
14. [Mô hình trạng thái booking](#14-mô-hình-trạng-thái-booking)
15. [Thanh toán VNPay và idempotency](#15-thanh-toán-vnpay-và-idempotency)
16. [Event, async, email và scheduler](#16-event-async-email-và-scheduler)
17. [Flyway và quản lý schema](#17-flyway-và-quản-lý-schema)
18. [Cấu hình, Docker và triển khai](#18-cấu-hình-docker-và-triển-khai)
19. [Logging, metrics và hiệu năng](#19-logging-metrics-và-hiệu-năng)
20. [Kiểm thử backend](#20-kiểm-thử-backend)
21. [Đọc trọn một luồng nghiệp vụ](#21-đọc-trọn-một-luồng-nghiệp-vụ)
22. [Giới hạn hiện tại và hướng mở rộng](#22-giới-hạn-hiện-tại-và-hướng-mở-rộng)
23. [Câu hỏi phỏng vấn và đáp án gợi ý](#23-câu-hỏi-phỏng-vấn-và-đáp-án-gợi-ý)
24. [Lộ trình học và bài tập](#24-lộ-trình-học-và-bài-tập)
25. [Vì sao chọn giải pháp này thay vì giải pháp khác?](#25-vì-sao-chọn-giải-pháp-này-thay-vì-giải-pháp-khác)

## 1. Cách học và bản đồ hệ thống

Với mỗi chương, làm bốn việc: giải thích bằng lời của mình, tìm lớp tương ứng, chạy một test, rồi thay đổi một tình huống biên. Đừng chỉ học thuộc annotation.

### Kiến trúc

Backend là một ứng dụng Spring Boot dạng **monolith**, tổ chức package theo chức năng. Có nhiều module nghiệp vụ không đồng nghĩa với microservices: các module vẫn cùng tiến trình và cùng triển khai.

```text
HTTP request
  -> Security filter (xác thực token)
  -> Controller + method security (kiểm tra quyền)
  -> Service (quy tắc nghiệp vụ, transaction)
  -> Repository / Hibernate
  -> PostgreSQL

Service -> Redis (OTP, soft-lock)
Service -> event sau commit -> tác vụ async -> SMTP / Zalo
Scheduler -> xử lý booking hết hạn
VNPay -> IPN -> xác minh -> transaction payment + booking
```

| Package | Trách nhiệm |
|---|---|
| auth, user, security | Đăng ký, đăng nhập, tài khoản, token, quyền |
| otp | Sinh, lưu và kiểm tra OTP |
| inventory | Khách sạn, loại phòng, phòng vật lý |
| availability | Tồn phòng theo loại phòng và ngày |
| booking | Giữ phòng, hủy, xác nhận, check-in/out |
| payment | Tạo thanh toán, nhận IPN, lưu giao dịch |
| notification | Event, email, Zalo, nhật ký gửi |
| admin, report | Quản trị, dashboard, báo cáo |
| common | Entity nền, exception, cấu trúc lỗi |
| config | Cấu hình có kiểu dữ liệu, security, executor |

**Controller** biết HTTP. **Service** biết quy tắc nghiệp vụ. **Repository** biết cách truy xuất dữ liệu. **DTO** là hợp đồng dữ liệu qua biên API. **Entity** biểu diễn đối tượng được ORM quản lý.

Các phiên bản khai báo trong `pom.xml`: Java 21, Spring Boot 3.3.4, JJWT 0.12.6, Testcontainers 1.20.2. Compose dùng PostgreSQL 16 và Redis 7. Đây là phiên bản dự án, không phải tuyên bố phiên bản mới nhất.

## 2. Java cốt lõi

### Kiểu dữ liệu, tham chiếu và null

Primitive như `int`, `long`, `boolean` không nhận null. Wrapper như `Integer`, `Long` nhận null, phù hợp field request có thể bị thiếu.

Unboxing `Integer` null sang `int` gây `NullPointerException`. Vì vậy `@NotNull` và kiểm tra ở biên rất quan trọng. Tuy nhiên gọi service trực tiếp từ test/scheduler không tự đi qua validation của controller.

Java luôn truyền tham số theo giá trị. Với object, giá trị được truyền là tham chiếu: sửa thuộc tính object có thể được caller nhìn thấy, nhưng gán tham số sang object khác không đổi biến của caller.

### equals, hashCode và collection

`==` so sánh danh tính object; `equals` so sánh theo quy tắc lớp định nghĩa. Không so sánh ID kiểu Long bằng `==`.

- List: có thứ tự, cho phép trùng, dùng cho danh sách booking.
- Set: loại trùng theo equals/hashCode, phù hợp tập quyền hoặc tiện ích.
- Map: tra cứu theo khóa, ví dụ ngày -> RoomAvailability.
- HashMap không thread-safe; không dùng một map mutable dùng chung giữa request mà không có chiến lược đồng bộ.

Nếu hai object bằng nhau theo equals thì hashCode phải bằng nhau. Không dùng field mutable làm khóa hash rồi thay đổi field đó.

### Generics và Optional

`JpaRepository<Booking, Long>` diễn đạt entity Booking có ID Long. Generics giúp phát hiện sai kiểu khi biên dịch.

`Optional<Booking>` biểu diễn kết quả có thể không tồn tại:

```java
Booking booking = repository.findById(id)
    .orElseThrow(() -> new ResourceNotFoundException("Booking", id));
```

Không gọi `get()` khi chưa biết có giá trị. Không cần dùng Optional cho mọi field entity hay mọi tham số.

### Exception

Checked exception phải được xử lý hoặc khai báo; RuntimeException không có yêu cầu đó ở mức compiler. Đừng bắt Exception chỉ để bỏ qua: lỗi có thể bị che và transaction có thể commit dữ liệu dở dang.

Trong dự án, các lỗi nghiệp vụ có exception riêng: hết phòng, OTP hết hạn, không có quyền, trạng thái booking không hợp lệ. Exception cần truyền tải ý nghĩa, không tiết lộ stack trace cho client.

### BigDecimal cho tiền

Số thực nhị phân như double có sai số biểu diễn. Dùng BigDecimal cho tiền:

```java
BigDecimal nightlyRate = new BigDecimal("500000");
BigDecimal total = nightlyRate.multiply(BigDecimal.valueOf(2));
```

Tránh `new BigDecimal(0.1)`. Khi chia phải quyết định scale và rounding. `equals` xét cả scale: 1.0 khác 1.00; `compareTo` so giá trị số. Các test giá tiền nên dùng so sánh theo giá trị.

### Thời gian

| Kiểu | Dùng khi |
|---|---|
| LocalDate | Ngày nhận/trả phòng, không chứa giờ |
| Instant | Một thời điểm tuyệt đối: hết hạn hold, thanh toán |
| Duration | Khoảng thời gian theo giây/phút |
| ZoneId | Chuyển một thời điểm sang giờ địa phương |

Ngày lưu trú thường dùng khoảng **[checkIn, checkOut)**. Nhận ngày 10, trả ngày 12 nghĩa là hai đêm 10 và 11, không chiếm đêm ngày 12.

`LocalDate.now()` phụ thuộc múi giờ JVM. Ghi timestamp UTC trong DB không tự giải quyết mọi quy tắc “hôm nay” của khách sạn. Hướng cải thiện: truyền Clock và cấu hình timezone nghiệp vụ rõ ràng để test được thời điểm biên.

### Stream, lambda, record, Lombok

Stream diễn đạt filter/map/collect. Nó không tự làm truy vấn DB hiệu quả: map qua 100 entity có lazy association vẫn có thể sinh 100 query.

Record phù hợp dữ liệu nhỏ, có cấu trúc cố định như event hoặc principal. Record chỉ bất biến ở tham chiếu field; field chứa List mutable vẫn có thể bị sửa.

Lombok tạo getter/setter/constructor/builder khi compile, giảm boilerplate. Builder không tự kiểm tra nghiệp vụ. Cần cẩn thận equals/toString trên entity có quan hệ hai chiều vì có thể gây vòng lặp hoặc tải lazy ngoài ý muốn.

**Đọc code:** `common/BaseEntity.java`, `booking/entity/Booking.java`, `notification/event/BookingConfirmedEvent.java`.

## 3. OOP, SOLID và thiết kế lớp

Encapsulation gom dữ liệu và hành vi, kiểm soát cách thay đổi trạng thái. Inheritance tái sử dụng quan hệ “là một”; composition ghép các thành phần có trách nhiệm khác nhau. Service nhận repository và gateway là composition.

- **SRP:** OtpService quản lý OTP, EmailService gửi email; thay nhà cung cấp email không nên thay thuật toán kiểm tra OTP.
- **OCP:** có thể mở rộng kênh thông báo qua abstraction thay vì thêm if/else ở khắp nơi.
- **LSP:** implementation thay thế phải giữ hợp đồng; không được âm thầm đổi nghĩa “thanh toán thành công”.
- **ISP:** interface nhỏ theo nhu cầu consumer, không buộc service phụ thuộc API không sử dụng.
- **DIP:** logic cấp cao phụ thuộc abstraction; gateway/mock giúp tách gọi dịch vụ ngoài.

Repository pattern che chi tiết truy cập dữ liệu. DTO pattern tách hợp đồng API khỏi entity. Không cần tạo interface cho mọi lớp chỉ để “đúng SOLID”; chỉ thêm abstraction khi có lợi cho thay thế, kiểm thử hoặc ranh giới.

## 4. Maven và dependency

Maven đọc `pom.xml` để giải quyết dependency và thực thi plugin. Spring Boot parent quản lý nhiều phiên bản tương thích; không nên nâng lẻ thư viện nền mà không kiểm tra dependency tree.

| Scope | Ý nghĩa |
|---|---|
| compile | Có khi compile và runtime; mặc định |
| runtime | Cần khi chạy, không trực tiếp cần khi compile |
| test | Chỉ dùng compile/chạy test |
| provided | Môi trường chạy dự kiến cung cấp |

Lifecycle thông dụng:

```text
validate -> compile -> test -> package -> verify -> install -> deploy
```

`mvn test` chạy unit test qua Surefire. `mvn verify` đi qua cả integration-test/verify khi cấu hình Failsafe. `mvn package` tạo JAR nhưng chưa đến bước verify của Failsafe. `install` đưa artifact vào Maven repository cục bộ, không triển khai server.

Dự án đã cấu hình Failsafe cho `*IT`; API Docker 1.44 được đặt cho môi trường Testcontainers hiện tại. Đây là cấu hình tương thích đã dùng khi chạy test, không phải lý thuyết “mọi Docker đều cần 1.44”.

```powershell
mvn test
mvn verify
mvn dependency:tree
```

Thư mục `target/` là sản phẩm build, không phải source. Maven Wrapper giúp cố định công cụ build giữa máy, nhưng chưa được bổ sung trong phiên làm việc này.

## 5. Spring Boot, IoC và DI

IoC nghĩa là framework quản lý việc tạo/kết nối đối tượng. DI là cung cấp dependency cho đối tượng, thường qua constructor.

```java
@Service
class ExampleService {
    private final ExampleRepository repository;
    ExampleService(ExampleRepository repository) {
        this.repository = repository;
    }
}
```

Constructor injection làm dependency rõ ràng, dùng final được và dễ tạo instance trong test. `new ExampleService(...)` thủ công sẽ không tự có proxy transaction/async của Spring.

| Annotation | Vai trò |
|---|---|
| @SpringBootApplication | Điểm khởi động, scan component, auto-configuration |
| @Component / @Service | Đăng ký bean; Service diễn đạt lớp nghiệp vụ |
| @Repository | Thành phần truy cập dữ liệu; Spring Data tạo implementation repository |
| @Configuration / @Bean | Khai báo cách tạo bean |
| @ConfigurationProperties | Ánh xạ cấu hình vào object |
| @EnableScheduling / @EnableAsync | Bật cơ chế scheduler/async |
| @PreAuthorize | Kiểm tra quyền trước khi chạy method |

Bean mặc định thường là singleton trong application context. Singleton không đồng nghĩa thread-safe. Không giữ `currentUser`, booking đang xử lý hay request DTO trong field mutable của service singleton.

Auto-configuration chọn bean theo classpath và cấu hình. Thêm starter mail/JPA/Redis đưa dependency và kích hoạt cấu hình liên quan; vẫn phải cung cấp host, credentials và các lựa chọn nghiệp vụ.

**Đọc code:** `HotelBookingApplication.java`, `config/AsyncConfig.java`, `config/BookingProperties.java`.

## 6. HTTP, REST và Spring MVC

HTTP request gồm method, URL, headers, body. Response gồm status, headers, body. TLS/HTTPS bảo vệ dữ liệu trên đường truyền; JWT không thay thế TLS.

| Method | Dùng điển hình | Idempotent theo ngữ nghĩa HTTP |
|---|---|---|
| GET | Đọc tài nguyên | Có |
| POST | Tạo hoặc thực hiện hành động | Không mặc định |
| PUT | Thay thế biểu diễn tài nguyên | Có |
| PATCH | Cập nhật một phần | Không được mặc định giả định |
| DELETE | Xóa tài nguyên | Có, dù response các lần có thể khác |

Idempotent nghĩa là lặp lại cùng thao tác không thêm tác động mong muốn sau lần đầu, không có nghĩa byte response phải giống nhau.

Controller dùng `@RequestBody` đọc JSON, `@PathVariable` đọc ID trên đường dẫn, `@RequestParam` đọc query. Jackson chuyển JSON và object. `ResponseEntity` kiểm soát status/headers.

| Status | Ý nghĩa |
|---|---|
| 200 / 201 / 204 | Thành công / đã tạo / thành công không body |
| 400 | Input không hợp lệ |
| 401 | Chưa xác thực hoặc thông tin xác thực không hợp lệ |
| 403 | Không được phép |
| 404 | Không tìm thấy |
| 409 | Xung đột trạng thái, tùy hợp đồng API |
| 429 | Vượt giới hạn yêu cầu |
| 500 / 502 / 503 | Lỗi server / upstream / tạm không sẵn sàng |

Đây là ý nghĩa mong muốn khi thiết kế; cần controller test để chứng minh endpoint thực tế trả đúng status, nhất là lỗi từ security filter.

Không trả entity trực tiếp: dễ lộ password hash, sinh vòng lặp JSON, tải lazy không kiểm soát. DTO response chỉ chọn trường cần thiết.

Danh sách lớn cần pagination, giới hạn page size, sort ổn định. API “trả tất cả booking” có thể chậm và tốn RAM khi dữ liệu tăng.

## 7. Validation và xử lý lỗi

Có ba tầng bảo vệ:

1. **DTO:** định dạng, thiếu field, số lượng tối thiểu.
2. **Service:** quyền, ngày trả sau ngày nhận, sức chứa, trạng thái hợp lệ.
3. **Database:** NOT NULL, FK, UNIQUE, CHECK để giữ tính toàn vẹn kể cả khi có cạnh tranh.

`@NotNull` không chặn chuỗi rỗng; `@NotBlank` chặn null/rỗng/toàn khoảng trắng. `@Email` kiểm tra hình thức chứ không chứng minh sở hữu email. OTP chứng minh khả năng truy cập hộp thư tại thời điểm xác thực.

`@Valid` kích hoạt Bean Validation cho request được Spring xử lý; không tự kiểm tra mọi lời gọi method Java.

`@RestControllerAdvice` gom mapping exception -> response. Lỗi cần message hữu ích và fieldErrors cho validation. Không đưa SQL, credentials hay stack trace vào response.

Lỗi trong security filter có thể xảy ra trước controller, nên cần AuthenticationEntryPoint/AccessDeniedHandler khi muốn chuẩn hóa toàn bộ JSON lỗi.

**Đọc code:** `booking/dto/HoldBookingRequest.java`, `common/exception/GlobalExceptionHandler.java`.

## 8. PostgreSQL và mô hình dữ liệu

### Quan hệ chính

```text
Hotel -> RoomType -> Room
                 -> RoomAvailability (mỗi ngày)
User  -> Booking -> Payment -> PaymentTransactionLog
RoomType -> Booking
Role -> User
Hotel -> HotelImage
NotificationLog ghi nhận các lần gửi
```

Phòng vật lý khác loại phòng: “101” là một phòng; “Deluxe” là loại phòng. Booking hiện giữ tồn theo loại phòng/ngày, không nên diễn đạt rằng đã có cơ chế gán phòng vật lý toàn diện nếu chưa triển khai.

Primary key xác định bản ghi. Foreign key giữ tham chiếu hợp lệ. UNIQUE ngăn trùng. CHECK giữ điều kiện dữ liệu. Application validation cho thông báo tốt; DB constraint bảo vệ dữ liệu cuối cùng.

Ví dụ bất biến cần kiểm chứng:

```text
0 <= available_count <= total_count
check_out > check_in
(room_type_id, date) phải duy nhất
booking.code phải duy nhất
payment.transaction_ref phải duy nhất
```

Đây là danh sách bất biến nghiệp vụ; đối chiếu migration để biết mỗi điều kiện đã được enforce ở DB hay mới ở service.

### Index và SQL

Index giúp tìm kiếm/join/sort phù hợp nhanh hơn nhưng tốn lưu trữ và tăng chi phí ghi. Composite index phải thiết kế theo truy vấn; không thêm index vào mọi cột.

Ví dụ minh họa cần kiểm tra index đã có trước khi tạo:

```sql
SELECT *
FROM room_availability
WHERE room_type_id = 10
  AND date >= DATE '2026-11-10'
  AND date < DATE '2026-11-12'
ORDER BY date;
```

`EXPLAIN` mô tả kế hoạch; `EXPLAIN ANALYZE` thực sự chạy câu lệnh, nên cẩn thận với INSERT/UPDATE/DELETE. Sequential scan không luôn xấu: bảng nhỏ hoặc truy vấn lấy phần lớn bảng có thể phù hợp.

JOIN kết hợp dữ liệu giữa bảng. INNER JOIN chỉ giữ dòng khớp; LEFT JOIN giữ cả dòng bên trái không có liên kết. WHERE lọc trước nhóm; HAVING lọc kết quả nhóm. COUNT(*) đếm dòng; COUNT(column) bỏ null.

Backup chỉ có giá trị khi đã thử restore. Replica không thay backup: thao tác xóa nhầm cũng có thể được sao chép.

## 9. JPA, Hibernate và repository

JPA là đặc tả ORM; Hibernate là implementation; Spring Data JPA cung cấp repository abstraction trên JPA. Ba khái niệm này không đồng nhất.

Entity có các trạng thái: transient (mới tạo), managed (persistence context quản lý), detached (đã tách), removed (đánh dấu xóa).

Persistence context là bộ nhớ làm việc của ORM trong phạm vi quản lý. Dirty checking phát hiện thay đổi entity managed và đồng bộ xuống DB khi flush. `save()` không đồng nghĩa đã commit transaction.

`flush` đẩy SQL nhưng transaction vẫn có thể rollback. Constraint có thể phát hiện muộn lúc flush/commit, nên try/catch chỉ quanh `save()` chưa chắc bắt được mọi lỗi DB.

### Mapping

- @Entity, @Table: entity và bảng.
- @Id, @GeneratedValue: định danh.
- @ManyToOne, @OneToMany: quan hệ.
- @JoinColumn: cột FK.
- @Enumerated(STRING): lưu tên enum; đổi tên enum cần cân nhắc migration.
- @MappedSuperclass: kế thừa mapping field, như BaseEntity.
- Cascade điều khiển thao tác lan sang entity liên quan; không phải lúc nào cũng nên CascadeType.ALL.

### Lazy loading và N+1

LAZY trì hoãn tải quan hệ. EAGER yêu cầu dữ liệu liên quan sẵn có theo hợp đồng ORM, không bảo đảm chỉ một query.

N+1: một query lấy danh sách N booking, sau đó mỗi booking lại query room type/hotel/user. Hướng xử lý: fetch join, entity graph, projection DTO và pagination phù hợp.

Fetch join collection cùng pagination có các bẫy về nhân bản dòng và giới hạn ở bộ nhớ; phải đo truy vấn thực tế.

OSIV giữ persistence context qua tầng web, giúp lazy loading khi tạo response nhưng có thể giấu query ngoài service. Không tắt OSIV mà chưa bảo đảm DTO được tạo với dữ liệu cần thiết trong transaction.

**Đọc code:** `booking/repository/BookingRepository.java`, các method `findAllWithDetails` và `findLockedById`.

## 10. Transaction và Spring proxy

### ACID

- Atomicity: một nhóm thay đổi DB thành công cùng nhau hoặc bị hủy.
- Consistency: giữ các ràng buộc được định nghĩa; transaction không tự viết đúng nghiệp vụ.
- Isolation: điều khiển khả năng quan sát và ảnh hưởng giữa giao dịch.
- Durability: commit thành công có độ bền theo cấu hình DB/lưu trữ.

Ví dụ: trừ tồn phòng và tạo booking phải thuộc cùng transaction DB. Nếu tạo booking thất bại, không được để tồn đã bị trừ.

### Isolation

Dirty read là đọc dữ liệu chưa commit. Non-repeatable read là đọc lại cùng dòng thấy khác. Phantom liên quan tập dòng thay đổi theo điều kiện. Lost update là ghi đè cập nhật của giao dịch khác.

Các mức phổ biến: Read Committed, Repeatable Read, Serializable. Serializable có thể hủy giao dịch do xung đột; ứng dụng cần xử lý retry thích hợp. Chỉ thêm @Transactional không tự loại bỏ mọi race condition.

### Spring proxy và rollback

Với chế độ proxy thông thường, lời gọi từ bên ngoài qua proxy mới được áp dụng transaction; tự gọi method trong cùng object không đi qua proxy. Vì vậy scheduler trước đây tự gọi method annotated không có transaction như mong đợi. RuntimeException/Error mặc định dẫn tới rollback; checked exception cần cấu hình phù hợp, chẳng hạn rollbackFor. Tham khảo [Spring: Using @Transactional](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html). Trang tham khảo có thể hiển thị phiên bản Spring mới hơn dự án; không sao chép cấu hình mới mà không đối chiếu phiên bản.

| Propagation | Ý nghĩa khái quát |
|---|---|
| REQUIRED | Tham gia transaction hiện có, nếu chưa có thì tạo |
| REQUIRES_NEW | Tạo transaction độc lập, tạm ngưng giao dịch ngoài |
| SUPPORTS | Tham gia nếu có; nếu không có thì chạy không transaction |
| MANDATORY | Yêu cầu caller đã có transaction |

REQUIRES_NEW cần connection riêng khi có giao dịch ngoài và có thể tăng áp lực connection pool. readOnly là gợi ý/tối ưu theo framework/provider, không phải quyền bảo mật cấm ghi tuyệt đối.

### TransactionTemplate

Dự án dùng TransactionTemplate cho expiration và IPN để nhìn rõ biên begin/commit/rollback:

```java
try {
    return template.execute(status -> processInsideTransaction());
} catch (RuntimeException ex) {
    return errorResponse();
}
```

Đặt catch ở ngoài execute giúp xử lý cả lỗi phát sinh lúc commit. Nếu nuốt exception bên trong mà không rollback, dữ liệu dở dang có thể được commit.

**Điểm giới hạn:** transaction JPA không rollback được Redis, email đã gửi hoặc tiền đã thanh toán ở VNPay. Với nhiều hệ thống, cần idempotency, bù trừ, đối soát hoặc outbox.

**Đọc code:** `booking/service/BookingExpirationScheduler.java`, `payment/service/PaymentService.java`.

## 11. Concurrency và chống overbooking

### Vì sao có race condition?

Hai khách đọc “còn 1 phòng” trước khi ai cập nhật. Nếu cả hai cùng tạo booking, hệ thống bán hai lần cùng một suất phòng.

`synchronized` chỉ đồng bộ trong một JVM và cùng monitor. Nó không điều phối hai instance backend hoặc một tiến trình khác ghi DB.

### Pessimistic locking

Truy vấn `FOR UPDATE` giữ khóa dòng và chặn thao tác khóa/ghi xung đột cho tới khi transaction kết thúc. Đọc thường trong PostgreSQL không nhất thiết bị khóa dòng này chặn. Khi khóa nhiều dòng, giữ thứ tự truy cập nhất quán giúp giảm deadlock. Xem [PostgreSQL 16: Explicit Locking](https://www.postgresql.org/docs/16/explicit-locking.html).

Trong dự án, `RoomAvailabilityRepository.lockForUpdate()` khóa các ngày thuộc khoảng lưu trú, theo thứ tự ngày. Service kiểm tra đủ dòng và đủ tồn rồi trừ mỗi ngày.

```text
A khóa tồn phòng -> thấy 1 -> trừ thành 0 -> tạo booking -> commit
B chờ khóa      -> đọc trạng thái sau A -> thấy 0 -> báo hết phòng
```

Thiếu một ngày inventory phải coi là không đủ khả năng phục vụ cả kỳ nghỉ; không được chỉ kiểm tra ngày đầu.

### Optimistic locking và cập nhật có điều kiện

Optimistic locking thường dùng @Version: cập nhật kèm version cũ; version đã đổi thì thất bại. Phù hợp khi xung đột ít, cần retry có giới hạn. Đây là kỹ thuật để học thêm, không phải cơ chế chính đang triển khai.

Một cách khác là SQL có điều kiện:

```sql
UPDATE room_availability
SET available_count = available_count - 1
WHERE id = :id AND available_count > 0;
```

Số dòng cập nhật bằng 0 nghĩa là không thể đặt. Với nhiều ngày, vẫn cần transaction để rollback các ngày trước nếu một ngày hết.

### Khóa ở đúng tài nguyên

Khóa inventory bảo vệ số lượng phòng. Khóa booking bảo vệ chuyển trạng thái confirm/cancel/expire. Khóa payment bảo vệ một callback được xử lý tuần tự. Một loại khóa không thay thế tất cả loại còn lại.

Deadlock có thể xảy ra khi A giữ khóa X chờ Y còn B giữ Y chờ X. Giảm bằng transaction ngắn, thứ tự khóa thống nhất và retry chọn lọc cho lỗi transient. Không retry mọi exception.

Test đã chạy trong dự án: 20 tài khoản khác nhau tranh một phòng, đúng một thành công. Nó chứng minh kịch bản đó, không chứng minh mọi tổ hợp cancel/IPN/expiration hay khả năng chịu tải production.

## 12. Redis, TTL, OTP và soft-lock

Redis là kho key-value trong bộ nhớ với các kiểu dữ liệu và khả năng persistence tùy cấu hình. Trong dự án Redis chủ yếu lưu trạng thái tạm thời, không chỉ “cache tăng tốc”.

### TTL

TTL là thời gian sống của key. TTL hết không đồng nghĩa mọi tác vụ nghiệp vụ liên quan tự được thực hiện. Key giữ chỗ hết hạn không tự tăng inventory PostgreSQL; scheduler thực hiện việc đó.

### Soft-lock

`RoomLockService.tryAcquire()` dùng setIfAbsent kèm TTL, tương ứng ý tưởng SET NX với hạn dùng. Key chứa roomType, khoảng ngày và userId.

Do key có userId, hai khách khác nhau vẫn cùng đi tiếp tới DB. Mục tiêu là chặn cùng người bấm nhiều lần; DB lock mới quyết định người lấy được phòng cuối.

Soft-lock không phải idempotency key đầy đủ: nó từ chối trùng chứ chưa trả lại kết quả request đầu tiên. Thiết kế idempotency bền vững thường lưu request key, hash input và kết quả.

Hướng nâng cao: giá trị lock là token sở hữu ngẫu nhiên, release bằng thao tác so sánh rồi xóa nguyên tử. Xóa key vô điều kiện có thể xóa lock mới nếu lock cũ đã hết hạn trong lúc request chạy lâu.

### OTP

Dự án sinh OTP 6 chữ số bằng SecureRandom, lưu code và số lần sai trong Redis, có TTL/cooldown/max attempts.

- SecureRandom phục vụ ngẫu nhiên bảo mật; Random không phù hợp tạo bí mật.
- Không log OTP hoặc token.
- Hạn dùng và giới hạn lần thử giảm cửa sổ brute force.
- Cooldown theo email không thay thế rate limit theo IP/tài khoản.
- OTP đúng phải được tiêu thụ để không tái sử dụng.

**Giới hạn code hiện tại:** một chuỗi GET -> kiểm tra -> SET/DELETE không nguyên tử chỉ vì mỗi lệnh Redis là nguyên tử. Hai request có thể cùng đọc số lần thử cũ hoặc cùng kiểm tra OTP đúng. Bài tập cải thiện là dùng Lua hoặc cơ chế nguyên tử thích hợp; chưa coi đây là tính năng đã có.

## 13. Spring Security, JWT và phân quyền

### Authentication và authorization

Authentication trả lời “ai đang gọi?”. Authorization trả lời “người đó được làm gì với tài nguyên này?”.

Luồng hiện tại:

```text
Bearer token -> kiểm tra chữ ký/exp/type
  -> tải user từ DB -> kiểm tra ACTIVE/LOCKED
  -> tạo Authentication -> SecurityContext
  -> @PreAuthorize -> kiểm tra role và phạm vi dữ liệu
```

Tải user từ DB mỗi request giúp áp dụng trạng thái khóa/quyền hiện tại nhưng có chi phí DB. Vì vậy hệ thống dùng JWT không đồng nghĩa hoàn toàn không truy vấn DB.

### JWT

JWT của dự án là token ký dạng JWS, thường có header.payload.signature. Payload mã hóa Base64URL có thể đọc được; ký không phải mã hóa nội dung.

`sub` là subject, `iat` là lúc phát hành, `exp` là thời điểm hết hạn. RFC định nghĩa các claim này; ứng dụng quyết định claim nào bắt buộc. Dự án chủ động từ chối token thiếu exp. Tham khảo [RFC 7519](https://www.rfc-editor.org/info/rfc7519/).

Claim riêng hiện có uid, role, type. type phân biệt ACCESS/REFRESH. Mặc định cấu hình access 30 phút, refresh 7 ngày. Kiểm tra chữ ký mà bỏ exp/type vẫn là thiếu bước kiểm tra.

HMAC dùng bí mật chung để ký/xác minh. Bất kỳ bên nào có khóa HMAC đều có khả năng ký, nên không phân phối khóa cho browser. Khóa cần entropy đủ mạnh, không chỉ chuỗi dễ đoán dài hơn 32 ký tự.

Refresh token dài hạn cũng là credential. Hướng mở rộng gồm rotation, phát hiện reuse, revocation và lưu hash token/session. Dự án chưa nên được mô tả là có đầy đủ các cơ chế này.

### Password và BCrypt

BCrypt là password hashing có salt và chi phí tính toán; không giải mã để lấy password gốc. Khi login dùng matches để kiểm tra. Không so hash của hai lần encode vì salt có thể khác.

Work factor cao hơn làm brute force tốn kém hơn nhưng cũng tăng CPU đăng nhập. Chọn bằng đo trên môi trường mục tiêu.

### RBAC và phạm vi dữ liệu

Role GUEST/STAFF/ADMIN là RBAC. Nhưng “là STAFF” chưa đủ: phải kiểm tra hotel được phân công. “Là GUEST” chưa đủ: phải kiểm tra booking thuộc user.

`HotelAccess` hỗ trợ kiểm tra phạm vi tại method security. Hiding nút trên UI không bảo vệ API. Đổi ID trong URL là cách test IDOR: user A không được đọc/sửa booking của B.

`hasRole("ADMIN")` tương ứng authority ROLE_ADMIN theo quy ước Spring Security.

### CORS, CSRF và cookie

CORS là chính sách trình duyệt cho truy cập khác origin, không phải hệ thống phân quyền. curl và server khác không bị CORS chặn như browser.

CSRF khai thác việc browser tự gửi credential như cookie. API dùng Bearer header theo cách không tự gắn credential có mô hình rủi ro khác cookie authentication. Không tắt CSRF theo thói quen mà không hiểu cách credential được gửi.

HttpOnly ngăn JavaScript đọc cookie, không ngăn browser gửi cookie và không tự loại bỏ CSRF. Secure yêu cầu HTTPS khi gửi cookie. SameSite giảm một số đường tấn công khác site.

Thông tin staff của dự án hiện được lấy qua backend /api/auth/me thay vì giả định JWT có claim hid.

**Đọc code:** `security/JwtTokenProvider.java`, `JwtAuthenticationFilter.java`, `HotelAccess.java`, `config/SecurityConfig.java`.

## 14. Mô hình trạng thái booking

State machine giúp định nghĩa thao tác hợp lệ và tác dụng phụ.

| Trạng thái hiện tại | Hành động | Trạng thái tiếp theo | Tồn phòng |
|---|---|---|---|
| Chưa có | Hold hợp lệ | PENDING_PAYMENT | Trừ một lần |
| PENDING_PAYMENT | IPN thành công, điều kiện hợp lệ | CONFIRMED | Không trừ thêm |
| PENDING_PAYMENT | Hết hạn | EXPIRED | Hoàn một lần |
| PENDING_PAYMENT / CONFIRMED | Hủy hợp lệ | CANCELLED | Hoàn theo logic hiện có |
| CONFIRMED | Check-in | CHECKED_IN | Không trừ lại |
| CHECKED_IN | Check-out | CHECKED_OUT | Không trừ lại |
| Chưa có | Walk-in | CONFIRMED | Trừ một lần |

Inventory là số lượng theo ngày, nên không đơn giản “check-out xong cộng một vào mọi ngày”.

Quy tắc trạng thái phải kiểm tra sau khi lấy khóa bản ghi để tránh sử dụng thông tin lỗi thời. Scheduler có thể đọc danh sách candidate trước; khi xử lý từng booking phải đọc lại trong transaction.

Các chính sách chưa được chứng minh đầy đủ: hoàn tiền sau hủy, nhận phòng sớm, trả phòng muộn, no-show, đối soát thanh toán tới muộn. Cần xác định nghiệp vụ trước khi viết code.

## 15. Thanh toán VNPay và idempotency

### Return URL và IPN

Return URL phục vụ trình duyệt quay lại sau thanh toán. IPN là callback server-to-server. Không tin query string do browser gửi để xác nhận đã nhận tiền.

Luồng:

1. Kiểm tra booking thuộc user, còn PENDING_PAYMENT và chưa hết hold.
2. Tạo Payment với amount lấy từ server.
3. Tạo URL đã ký gửi sang VNPay Sandbox.
4. Nhận IPN, xác minh chữ ký và mã giao dịch.
5. Khóa payment, kiểm tra amount và trạng thái.
6. Cập nhật payment/booking trong transaction.
7. Commit rồi xử lý thông báo.

HMAC xác thực tính toàn vẹn và nguồn có bí mật chung. Chuỗi ký cần canonicalization: chọn field, sắp xếp, encoding đúng. Chỉ sai cách encode dấu cách cũng có thể làm chữ ký khác.

Không tự sửa thuật toán từ phỏng đoán; đối chiếu tài liệu merchant và vector test của phiên bản tích hợp.

### Idempotency

Callback có thể gửi lại do timeout. Kiểm tra payment đã xử lý giúp tránh cập nhật lại. Khi có hai callback cùng lúc, phải kết hợp kiểm tra với khóa hoặc cập nhật nguyên tử.

Phân biệt:

- Gửi lặp một IPN.
- Hai payment khác nhau cho cùng booking.
- Tiền đã thu nhưng hold đã hết.
- Server commit thành công nhưng response bị mất.

Các trường hợp sau cần chính sách đối soát/hoàn tiền; khóa DB không tự giải quyết việc tiền đã đi ở hệ thống ngoài.

### Transaction và side effect

Nếu confirm booking thất bại, cập nhật SUCCESS trong DB phải rollback cùng giao dịch. TransactionTemplate trong PaymentService bao quanh xử lý để lỗi commit cũng được trả về dạng lỗi IPN.

Không giữ DB transaction trong lúc chờ người dùng thanh toán; transaction chỉ tồn tại ngắn khi tạo yêu cầu hoặc xử lý callback.

**Đọc code:** `payment/service/PaymentService.java`, `VNPayGatewayService.java`, `payment/controller/PaymentController.java`. Tích hợp hiện dùng Sandbox, chưa phải bằng chứng thanh toán production.

## 16. Event, async, email và scheduler

### Event sau commit

BookingConfirmedEvent và PaymentSuccessEvent diễn đạt điều đã xảy ra. Listener AFTER_COMMIT tránh gửi xác nhận cho transaction sau đó rollback.

Nhưng event trong bộ nhớ không bền vững: app có thể chết sau commit trước khi gửi. AFTER_COMMIT không đồng nghĩa exactly-once delivery.

**Outbox** là hướng nâng cao: ghi event vào bảng cùng transaction với booking, worker đọc/gửi/retry, consumer deduplicate. Dự án chưa triển khai outbox hay message broker.

### Async và thread pool

@Async chuyển tác vụ qua executor nếu lời gọi đi qua cơ chế proxy. Request không phải chờ toàn bộ SMTP, nhưng công việc vẫn dùng CPU, bộ nhớ và connection.

Executor dự án có core 2, max 5, queue 100. Đây là giới hạn cấu hình, không phải số email/giây. Cần theo dõi queue đầy, rejection, timeout và shutdown.

Transaction/context của thread gọi không tự truyền nguyên vẹn sang thread async. Tác vụ DB ở worker cần transaction của nó; event nên chứa ID rồi worker tải dữ liệu cần thiết.

### SMTP, Thymeleaf và Zalo

JavaMail gửi email qua SMTP; Thymeleaf render template HTML. Escape dữ liệu người dùng để không chèn markup ngoài ý muốn. SMTP chấp nhận message chưa chứng minh thư đến inbox; có thể bị spam/bounce.

Không log credential, OTP hay toàn bộ dữ liệu cá nhân. Không giữ connection DB lâu trong lúc gọi mạng chậm nếu có thể tách bước tải dữ liệu, gửi và ghi kết quả.

Zalo là kênh tích hợp tùy cấu hình. Có code không đồng nghĩa đã kiểm chứng gửi thật, fallback hay retry bền vững.

### Scheduler

fixedDelay tính khoảng nghỉ sau lần chạy trước hoàn tất; fixedRate định lịch theo chu kỳ bắt đầu. Nhiều instance có thể cùng chạy scheduled job.

Muốn an toàn cần xử lý idempotent và khóa/cập nhật điều kiện. Scheduler phải đọc lại trạng thái trước hoàn kho, không tin danh sách candidate đã cũ. Có thể dùng distributed scheduler lock khi phù hợp, nhưng vẫn cần bảo vệ dữ liệu ở DB.

## 17. Flyway và quản lý schema

Flyway chạy migration theo version và ghi lịch sử/checksum. Dự án có V1..V10: user/role, inventory, availability, booking, payment, log và ảnh/dữ liệu seed.

JPA ddl-auto=validate kiểm tra mapping có phù hợp schema; Flyway chịu trách nhiệm thay đổi schema. Validate không chứng minh mọi index, query và nghiệp vụ đều đúng.

Không chỉnh migration đã áp dụng ở môi trường dùng chung để “cho chạy được”. Tạo migration mới, có kế hoạch backfill và rollback/roll-forward.

Lỗi integration test từng xảy ra khi xóa room_type trước dữ liệu room_availability tham chiếu nó. Foreign key đang bảo vệ dữ liệu đúng. Test hiện tạo fixture riêng trong container và giữ seed thay vì xóa bảng cha sai thứ tự.

Khi migrate production: backup, thử trên bản sao dữ liệu, xét lock kéo dài và tương thích phiên bản app cũ/mới. Seed demo cần phân biệt với dữ liệu bắt buộc như role.

## 18. Cấu hình, Docker và triển khai

Cấu hình tách khỏi code: DB, Redis, JWT secret, SMTP, VNPay. @ConfigurationProperties làm cấu hình có kiểu dữ liệu; có thể bổ sung validation để fail fast khi thiếu secret.

Profile docker dùng hostname service Compose thay vì localhost. Trong container, localhost là chính container đó, không phải máy host hay container PostgreSQL.

| Khái niệm | Giải thích |
|---|---|
| Image | Gói filesystem và cấu hình để chạy |
| Container | Instance đang chạy từ image |
| Volume | Dữ liệu tách khỏi vòng đời container |
| Port mapping | Ánh xạ cổng host sang cổng container |
| Network | Cho service liên lạc theo tên |
| Healthcheck | Lệnh kiểm tra định kỳ, không thay test nghiệp vụ |

depends_on với health condition hỗ trợ thứ tự khởi động; không bảo đảm dependency luôn khỏe sau đó. App vẫn cần timeout và xử lý mất kết nối.

Readiness: có sẵn sàng nhận traffic không? Liveness: có cần restart không? Không nên restart liên tục chỉ vì dependency ngoài tạm lỗi mà chưa cân nhắc hậu quả.

Production còn cần TLS, quản lý secret, backup/restore, resource limit, log retention, deployment rollback và monitoring. Không lưu .env thật trong Git.

## 19. Logging, metrics và hiệu năng

Log giải thích từng sự kiện. Metrics biểu diễn số đo theo thời gian. Trace liên kết các bước của một request qua thành phần.

Dự án có SLF4J, Actuator, Micrometer counters cho hold. Có annotation @Timed không tự bảo đảm metric xuất hiện trong mọi cấu hình; phải kiểm tra aspect/instrumentation thực tế. Khai báo expose prometheus cũng chưa đủ nếu thiếu registry Prometheus.

Không dùng userId/email/bookingId làm metric tag không giới hạn: cardinality cao gây tốn bộ nhớ/lưu trữ. ID phù hợp hơn trong log có chính sách bảo vệ.

### Đo hiệu năng đúng

- Latency: thời gian phản hồi, xem p50/p95/p99.
- Throughput: số yêu cầu thực tế mỗi giây.
- Error rate: phân biệt lỗi hệ thống với từ chối nghiệp vụ mong đợi.
- Saturation: CPU, RAM, connection pool, thread pool, lock wait.

20 virtual users không đồng nghĩa 20 RPS. Nếu mỗi người chờ response và nghỉ, throughput phụ thuộc latency và thời gian nghỉ.

Load test đo tải dự kiến; stress tìm giới hạn; spike tạo đột biến; soak giữ tải lâu để thấy rò rỉ/tích tụ.

Test giữ phòng phải khôi phục fixture giữa lượt; nếu inventory đã hết từ lượt trước thì so sánh latency/tỷ lệ thành công bị sai. Dùng nhiều tài khoản để tránh chỉ đo Redis double-submit.

Khi chậm: xem log/status -> query count -> EXPLAIN -> lock wait -> pool -> CPU/GC. Đừng bắt đầu bằng tăng thread pool hoặc cache mọi thứ.

Cache dữ liệu phòng trống có thể cũ; quyết định giữ phòng vẫn phải kiểm tra nguồn dữ liệu có thẩm quyền trong transaction.

## 20. Kiểm thử backend

| Loại | Kiểm tra | Không chứng minh |
|---|---|---|
| Unit + Mockito | Nhánh logic, gọi dependency | SQL/transaction/lock thật |
| Web slice / MockMvc | HTTP, validation, phân quyền | Toàn bộ mạng/dịch vụ ngoài |
| Repository test | Query, mapping, constraints | Luồng người dùng đầy đủ |
| Testcontainers integration | DB/Redis/Flyway thật | Production scale hay VNPay thật |
| E2E | Luồng xuyên hệ thống | Mọi trường hợp biên |
| Performance | Đặc tính dưới tải cụ thể | Tính đúng của mọi nghiệp vụ |

Arrange chuẩn bị, Act gọi hành vi, Assert kiểm tra kết quả. Test nên kiểm tra hợp đồng, không chỉ lặp lại cấu trúc implementation.

### Mockito đã gặp trong dự án

Nếu một tham số dùng matcher, các tham số còn lại cũng phải dùng matcher:

```java
when(repository.findByStatusAndHoldExpiresAtBefore(
    eq(BookingStatus.PENDING_PAYMENT), any(Instant.class)))
    .thenReturn(List.of());
```

Stubbing thừa bị strict Mockito báo lỗi; đặt stub vào đúng test cần nó thay vì tắt strictness toàn bộ.

Overloaded method có thể khiến any() chọn overload khác với lời gọi thật. Verify event cụ thể giúp kiểm tra cả loại event và ID:

```java
verify(eventPublisher).publishEvent(new BookingConfirmedEvent(999L));
```

### Test concurrency

CountDownLatch giúp các worker bắt đầu gần cùng thời điểm. AtomicInteger đếm an toàn giữa thread. Cần timeout để không treo test, thu thập lỗi bất ngờ và dọn executor/container.

Ngoài đếm thành công, nên assert số booking và inventory sau commit. Muốn kiểm tra transaction thật phải gọi Spring bean qua context, không chỉ new service với mock.

### Trạng thái đã kiểm chứng

Lần verify gần nhất trong phiên làm việc: **61 unit test và 1 integration test đạt**. Integration test là 20 request giữ phòng cuối cùng. Frontend không nằm trong chương trình học này.

Con số này không phải coverage %. Chưa có bằng chứng cho toàn bộ payment concurrency, mọi endpoint security hoặc E2E VNPay.

```powershell
mvn test
mvn verify
mvn "-Dtest=JwtTokenProviderTest,SecurityRegressionTest" test
```

Kết quả Surefire ở target/surefire-reports; Failsafe ở target/failsafe-reports. Không dùng báo cáo cũ làm kết quả cho code mới.

## 21. Đọc trọn một luồng nghiệp vụ

### Đăng ký

AuthController -> DTO validation -> AuthService -> chuẩn hóa email -> kiểm tra user -> BCrypt -> lưu UNVERIFIED -> OtpService -> EmailService.

Câu hỏi cần tự trả lời: DB đã lưu user nhưng SMTP lỗi thì sao? Hai request đăng ký cùng email có thể cùng vượt exists check không? UNIQUE ở DB xử lý thế nào? OTP đã bị consume nhưng DB activation rollback thì user làm gì?

### Giữ phòng

BookingController -> principal GUEST -> HoldBookingRequest -> BookingService.hold -> room type/user -> Redis soft-lock -> AvailabilityService.reserve -> khóa các ngày -> trừ kho -> tính tiền -> lưu PENDING_PAYMENT -> commit.

Câu hỏi: nếu Redis lock thành công nhưng DB save thất bại sau reserve thì DB và Redis có cùng rollback không? Hiện soft-lock vẫn có thể chờ TTL trong một số đường lỗi; đây là điểm cần hiểu và cải thiện.

### IPN và hết hạn

IPN: khóa payment -> kiểm tra -> khóa booking -> chuyển trạng thái -> commit -> event.

Expiration: lấy candidate -> transaction từng booking -> khóa booking -> đọc lại trạng thái -> hoàn inventory -> EXPIRED -> commit.

Cả hai cần khóa cùng booking để tránh vừa xác nhận vừa hoàn kho. Muốn chứng minh mọi interleaving phải có integration test chuyên biệt, không suy từ test giữ phòng cuối.

## 22. Giới hạn hiện tại và hướng mở rộng

| Chủ đề | Đã có | Chưa nên tuyên bố đã hoàn chỉnh |
|---|---|---|
| Architecture | Monolith tổ chức theo package | Microservices, Kubernetes |
| Locking | Pessimistic lock inventory/booking/payment | Mọi race đã được kiểm chứng |
| Redis | OTP, TTL, soft-lock | OTP workflow nguyên tử, cache phân tán toàn diện |
| JWT | Chữ ký, exp/type, trạng thái user | Rotation/reuse detection/revocation đầy đủ |
| Payment | VNPay Sandbox, IPN, transaction | Hoàn tiền, đối soát production, mọi callback muộn |
| Notification | Async, AFTER_COMMIT, log | Outbox, broker, exactly-once |
| Testing | Unit và một race integration test | Coverage gate, toàn bộ HTTP/E2E |
| Operations | Docker Compose, Actuator | CI/CD, HA, DR đã chứng minh |

Các chủ đề mở rộng đáng học: outbox, saga/bù trừ, retry với backoff/jitter, circuit breaker, distributed tracing, rate limiting, cursor pagination. Học dựa trên nhu cầu thực tế; không thêm tất cả chỉ để tăng số công nghệ trong CV.

## 23. Câu hỏi phỏng vấn và đáp án gợi ý

1. **Vì sao dùng Redis mà vẫn cần PostgreSQL lock?** Redis key theo user chặn double-submit; DB lock điều phối mọi người tranh cùng inventory.
2. **@Transactional có tự ngăn đặt trùng không?** Không. Phải kết hợp kiểm tra nghiệp vụ với lock/conditional update/isolation thích hợp.
3. **Tại sao trả ngày 12 chỉ trừ đêm 10 và 11?** Vì khoảng lưu trú [10,12), ngày trả là biên loại trừ.
4. **Vì sao dùng BigDecimal?** Tiền cần số học thập phân và chính sách làm tròn rõ ràng.
5. **save có nghĩa là dữ liệu đã bền vững chưa?** Chưa; flush/commit có thể xảy ra sau và có thể lỗi.
6. **Self-invocation gây lỗi gì?** Lời gọi không qua proxy có thể bỏ qua advice transaction/async dự kiến.
7. **readOnly có ngăn truy cập trái phép không?** Không; authorization là trách nhiệm security.
8. **Có thể dùng synchronized thay DB lock không?** Không đủ khi nhiều instance/tiến trình cùng ghi DB.
9. **Deadlock xử lý ra sao?** Thống nhất thứ tự khóa, giữ giao dịch ngắn, nhận diện lỗi transient và retry giới hạn.
10. **JWT có giấu thông tin payload không?** Token ký đang dùng không mã hóa payload.
11. **Tại sao token hợp lệ nhưng user vẫn bị từ chối?** User có thể bị khóa, chưa active hoặc thiếu quyền/phạm vi tài nguyên.
12. **Có role STAFF là được sửa mọi booking?** Không; phải kiểm tra hotel được phân công.
13. **OTP đúng có được dùng lần hai không?** Thiết kế yêu cầu dùng một lần; cần thao tác consume nguyên tử để giữ yêu cầu khi cạnh tranh.
14. **TTL Redis hết có hoàn kho không?** Không; DB inventory được scheduler xử lý riêng.
15. **Return URL có xác nhận thanh toán không?** Không dùng browser return làm nguồn chốt; xử lý IPN đã xác minh.
16. **Callback lặp lại thì sao?** Kiểm tra trạng thái dưới khóa hoặc thao tác nguyên tử, tránh thực hiện tác dụng phụ lần nữa.
17. **AFTER_COMMIT bảo đảm email không mất không?** Không; crash sau commit trước gửi vẫn có thể mất. Outbox giúp xử lý khoảng trống này.
18. **Async có miễn phí không?** Không; vẫn tiêu thụ worker/queue/connection và phải xử lý lỗi.
19. **N+1 là gì?** Một truy vấn danh sách cộng nhiều truy vấn lấy quan hệ cho từng dòng.
20. **Vì sao không dùng H2 cho test khóa PostgreSQL?** Khác DB có thể khác SQL, isolation và lock behavior; Testcontainers gần môi trường mục tiêu hơn.
21. **61 test đạt có chứng minh hệ thống production-ready không?** Không; cần biết phạm vi test, tải, bảo mật, vận hành và các tình huống chưa kiểm chứng.
22. **Test 20 request chứng minh gì?** Với fixture một phòng và luồng test đó, đúng một booking thành công.
23. **Nếu khách đã trả tiền nhưng hold hết hạn?** Cần ghi nhận/đối soát và chính sách bù trừ; không thể chỉ bỏ qua callback.
24. **Vì sao secret đặt ngoài code?** Giảm lộ khóa trong source và cho phép thay theo môi trường; vẫn cần bảo vệ log, backup và quyền truy cập secret.

Khi trả lời, dùng cấu trúc: vấn đề -> cơ chế đã triển khai -> bằng chứng test -> giới hạn còn lại. Không nhận đã làm những phần chỉ mới là hướng mở rộng.

## 24. Lộ trình học và bài tập

### Chặng 1 — Java, HTTP và cấu trúc ứng dụng

Đọc chương 1–7. Tự viết một DTO request, kiểm tra dữ liệu sai và mapping 400. Giải thích đường đi từ controller tới repository. Tính giá hai đêm bằng BigDecimal và viết test.

### Chặng 2 — DB và ORM

Đọc chương 8–9, 17. Vẽ quan hệ entity. Viết query lấy booking theo hotel và status. Bật log SQL trong môi trường test để tìm N+1. Giải thích FK từng gây lỗi fixture.

### Chặng 3 — Transaction và concurrency

Đọc chương 10–12, 14. Chạy test race hiện có. Viết thêm test cancel chạy đồng thời expiration và assert hoàn kho đúng một lần. Thử lỗi giữa trừ kho và save để quan sát rollback DB/Redis khác nhau.

### Chặng 4 — Security

Đọc chương 13. Viết test token hết hạn, sai chữ ký, refresh dùng như access, user bị khóa và staff khác hotel. Giải thích JWT decode khác verify. Kiểm tra không trả passwordHash.

### Chặng 5 — Payment và notification

Đọc chương 15–16. Dùng mock gateway kiểm tra chữ ký sai, amount sai, IPN lặp, commit lỗi. Viết test rollback không gửi thông báo và mô tả phương án xử lý callback tới muộn.

### Chặng 6 — Vận hành và đo đạc

Đọc chương 18–20. Chạy mvn verify với Docker. Đo API đọc trước, sau đó hold với fixture riêng. Ghi p95, error rate, throughput và tài nguyên; không bịa số liệu cho CV.

### Checklist tự đánh giá

- [ ] Tôi giải thích được vì sao dùng từng thành phần trong pom.xml.
- [ ] Tôi lần được một request từ filter tới DB và response.
- [ ] Tôi phân biệt được DTO, entity, repository, service.
- [ ] Tôi giải thích được save, flush, commit và rollback.
- [ ] Tôi hiểu khóa Redis khác khóa inventory và khóa booking.
- [ ] Tôi chỉ ra được biên transaction và khoảng trống với hệ thống ngoài.
- [ ] Tôi phân biệt được authentication, role và quyền theo tài nguyên.
- [ ] Tôi giải thích được IPN, chữ ký, idempotency và callback muộn.
- [ ] Tôi tự viết được một test regression có giá trị.
- [ ] Tôi trình bày được giới hạn dự án, không chỉ liệt kê công nghệ.

## 25. Vì sao chọn giải pháp này thay vì giải pháp khác?

### 25.1. Cách lập luận khi chọn công nghệ

Chọn công nghệ theo **bài toán, ràng buộc và bằng chứng**, không theo danh sách công nghệ “mạnh nhất”. Một lựa chọn hợp lý ở dự án học tập có thể chưa hợp lý cho hệ thống nhiều đội và hàng triệu giao dịch.

Các lập luận dưới đây là phân tích từ kiến trúc/code hiện có; không khẳng định đây là lịch sử quyết định của tác giả ban đầu. “Nên cân nhắc” là hướng thiết kế, không có nghĩa đã được triển khai hay benchmark trong dự án.

Mẫu trả lời phỏng vấn:

> “Với yêu cầu A và ràng buộc B, em dùng X vì C. Đổi lại phải xử lý D. Nếu yêu cầu chuyển thành E, em sẽ đánh giá Y bằng test/đo đạc F.”

Ví dụ:

> “Booking cần kiểm tra tồn phòng nhiều ngày trong một giao dịch. Em dùng row lock của PostgreSQL vì mọi instance đều chia sẻ cùng nguồn tồn kho. Đổi lại request có thể chờ khóa. Nếu lock wait cao, em sẽ đo và so sánh với cập nhật có điều kiện, chứ chưa kết luận cách hiện tại nhanh nhất.”

### 25.2. Monolith thay vì microservices

**Vì sao phù hợp:** booking, inventory và payment liên quan chặt; một ứng dụng và một DB giúp thực hiện transaction cục bộ, debug và triển khai đơn giản. Package theo nghiệp vụ vẫn tạo được ranh giới trong code.

**Đánh đổi:** triển khai các module cùng nhau; lỗi hoặc tài nguyên dùng quá mức của một module có thể ảnh hưởng phần khác. Scale từng module độc lập khó hơn.

**Khi chọn microservices:** có ranh giới nghiệp vụ ổn định, đội sở hữu độc lập, nhu cầu triển khai/scale khác nhau và năng lực vận hành hệ phân tán. Khi tách DB, transaction booking–payment không còn đơn giản; cần message, idempotency và bù trừ.

**Không nói:** “Microservices nhanh hơn monolith” hoặc “nhiều package nghĩa là microservices”.

### 25.3. Java + Spring Boot thay vì Servlet thuần, Node.js hoặc framework khác

**Vì sao phù hợp:** bài toán có nhiều quan hệ dữ liệu, transaction, security và kiểm thử; Spring cung cấp các thành phần tích hợp cùng mô hình Java có kiểu dữ liệu. Spring Boot giảm cấu hình khởi tạo so với ghép Servlet và thư viện thủ công.

**Đánh đổi:** dependency/proxy/auto-configuration có thể khó hiểu với người mới; cần quản lý bộ nhớ và thời gian khởi động. Framework không thay thế hiểu biết HTTP/SQL.

**Khi chọn phương án khác:** Node.js có thể phù hợp đội mạnh TypeScript và dịch vụ I/O; framework khác phù hợp năng lực đội hoặc yêu cầu footprint. Servlet thuần hữu ích để học nền tảng, nhưng phải tự ghép nhiều chức năng hơn.

Không có benchmark của dự án để kết luận Java nhanh hơn Node.js. Độ đúng của transaction đến từ thiết kế và DB, không do riêng ngôn ngữ.

### 25.4. Spring MVC thay vì WebFlux

**Vì sao phù hợp:** dự án dùng JPA/JDBC và JavaMail, là các API blocking. Spring cũng hướng dẫn MVC phù hợp với kiến trúc thông thường sử dụng persistence blocking. [Tài liệu Spring](https://docs.spring.io/spring-framework/reference/web/webflux/new-framework.html).

**Đánh đổi:** request blocking chiếm thread trong lúc chờ; cần giới hạn concurrency, connection pool và timeout.

**Khi chọn WebFlux:** workload nhiều kết nối chờ I/O và chuỗi xử lý non-blocking có chủ đích, đội hiểu reactive/backpressure. Đổi controller sang Mono nhưng giữ JPA blocking trên event loop không tự tăng hiệu năng.

### 25.5. Maven thay vì Gradle

**Vì sao phù hợp:** lifecycle quy ước rõ, Spring Boot parent quản lý dependency, Surefire/Failsafe tích hợp test dễ giải thích.

**Đánh đổi:** XML dài; logic build tùy biến phức tạp có thể khó diễn đạt.

**Khi chọn Gradle:** đội đã dùng, build nhiều module/tùy biến cần DSL và khả năng tổ chức build phù hợp. Không đổi chỉ vì dự đoán “nhanh hơn”; phải đo trên build thực tế và xét chi phí chuyển đổi.

### 25.6. PostgreSQL thay vì MongoDB hoặc chỉ Redis

**Vì sao phù hợp:** hotel–room type–booking–payment có nhiều quan hệ, FK và transaction nhiều dòng. PostgreSQL cho phép đặt ràng buộc ở DB và quản lý cạnh tranh gần dữ liệu.

**Đánh đổi:** cần migration, index và hiểu SQL/lock; schema không thể thay đổi tùy tiện.

**MongoDB phù hợp khi nào:** dữ liệu thiên về document/aggregate và cách truy vấn phù hợp mô hình đó. MongoDB cũng có transaction; không nên nói “NoSQL không có transaction”. Với dự án này, chuyển sang document DB chưa giải quyết rõ một khó khăn đủ lớn để bù chi phí đổi mô hình.

**Vì sao không chỉ Redis:** tồn phòng và thanh toán cần lịch sử bền vững, liên kết và đối soát. Redis có persistence tùy cấu hình, nhưng TTL và cấu hình lưu bền không thay thế thiết kế sổ giao dịch quan hệ.

### 25.7. PostgreSQL thay vì MySQL

Cả PostgreSQL và MySQL/InnoDB đều có thể xây hệ thống booking với transaction và khóa. Lý do hợp lý để giữ PostgreSQL là migration, query và integration test của dự án đã dựa trên PostgreSQL.

**Đánh đổi:** muốn chuyển phải kiểm tra SQL dialect, kiểu dữ liệu, generated ID, isolation và hành vi khóa; đổi JDBC URL chưa đủ.

**Khi chọn MySQL:** hạ tầng/đội đã vận hành tốt MySQL và thiết kế đã được kiểm chứng trên engine đó. Không có bằng chứng hiện tại để tuyên bố PostgreSQL luôn nhanh hơn hoặc MySQL không chống được overbooking.

### 25.8. JPA/Hibernate thay vì JDBC, MyBatis hoặc jOOQ

**Vì sao phù hợp:** CRUD và quan hệ entity xuất hiện nhiều. Repository, mapping và dirty checking giảm code lặp, phối hợp với transaction của Spring.

**Đánh đổi:** SQL có thể phát sinh ngoài dự đoán, N+1, lazy loading, flush muộn. Người viết vẫn phải biết SQL.

**Khi chọn công cụ sát SQL hơn:** báo cáo phức tạp, query cần kiểm soát kỹ hoặc đội muốn SQL tường minh. Có thể giữ JPA cho CRUD và dùng query/projection chuyên biệt cho báo cáo thay vì viết lại cả hệ thống.

**Bài tập:** đo số query khi trả 100 booking trước và sau fetch join/projection; không dùng độ dài code để đánh giá hiệu năng.

### 25.9. DTO thay vì trả Entity trực tiếp

**Vì sao phù hợp:** response chỉ chứa dữ liệu cần thiết, không lộ password hash hay quan hệ nội bộ; đổi schema entity ít kéo theo đổi API.

**Đánh đổi:** thêm lớp mapping, phải giữ DTO và logic chuyển đổi nhất quán.

**Khi trả entity có thể chấp nhận:** prototype rất nhỏ, dữ liệu không nhạy cảm và quan hệ đơn giản; vẫn cần kiểm tra serialization. Với user/payment của dự án, lợi ích của DTO lớn hơn phần boilerplate.

DTO không tự tạo security: vẫn phải kiểm tra quyền trước khi lấy/trả dữ liệu.

### 25.10. Constructor injection thay vì field injection hoặc tự new dependency

**Vì sao phù hợp:** dependency bắt buộc thể hiện trên constructor, dùng final được, test có thể truyền mock rõ ràng.

**Đánh đổi:** constructor dài khi lớp ôm nhiều trách nhiệm; đây thường là tín hiệu nên tách lớp, không phải lý do giấu dependency trong field.

**Field injection:** ngắn nhưng đối tượng có thể chưa hợp lệ khi tạo trực tiếp ngoài Spring. **Tự new:** phù hợp value object/helper thuần, không phù hợp khi mong dependency được Spring áp transaction/security/async.

### 25.11. BigDecimal thay vì double hoặc long

**Vì sao phù hợp:** tiền và phép tính phần trăm cần biểu diễn thập phân có chủ đích, tương thích NUMERIC trong DB.

**Đánh đổi:** cú pháp dài, phải quy định rounding và scale.

**Long vẫn hợp lý:** lưu tiền theo đơn vị nhỏ nhất bằng số nguyên là một thiết kế tốt nếu thống nhất đơn vị, tiền tệ và kiểm tra overflow. Không nói “chỉ BigDecimal mới dùng cho tiền”.

**Double:** không thích hợp cho các phép tính tiền yêu cầu chính xác thập phân do sai số biểu diễn. Khi giao tiếp VNPay, chuyển đổi đơn vị phải chính xác; không chỉ ép kiểu để bỏ phần lẻ.

### 25.12. LocalDate + Instant thay vì chỉ String, Date hoặc LocalDateTime

**Vì sao phù hợp:** ngày lưu trú là ngày lịch; thời điểm hết hold là một điểm trên trục thời gian. Hai khái niệm khác nhau nên dùng kiểu khác nhau.

**Đánh đổi:** cần xác định timezone khi chuyển đổi giữa ngày địa phương và Instant.

**LocalDateTime phù hợp:** giờ địa phương trong lịch cần diễn giải kèm timezone, ví dụ giờ mở quầy. Không dùng LocalDateTime đơn lẻ cho hết hạn toàn hệ thống nếu chưa biết múi giờ.

String phù hợp ở định dạng truyền tải, không nên là kiểu tính toán nghiệp vụ vì dễ sai parse, so sánh và validation.

### 25.13. Pessimistic lock thay vì optimistic lock, synchronized hoặc chỉ @Transactional

**Vì sao phù hợp:** phòng cuối là tài nguyên có thể tranh chấp; khóa rồi kiểm tra/trừ giúp các transaction tiếp cận số lượng theo thứ tự.

**Đánh đổi:** lock wait, khả năng deadlock và giảm throughput trên tài nguyên nóng. Phải giữ transaction ngắn, khóa đúng dòng và theo thứ tự nhất quán. PostgreSQL mô tả cụ thể các loại khóa và xung đột trong [Explicit Locking](https://www.postgresql.org/docs/16/explicit-locking.html).

| Phương án | Khi phù hợp | Đánh đổi |
|---|---|---|
| Pessimistic | Cần giữ ổn định bản ghi trong chuỗi đọc–kiểm tra–ghi | Chờ khóa/deadlock |
| Optimistic @Version | Xung đột tương đối ít, chấp nhận retry | Cần xử lý conflict và retry |
| Conditional UPDATE | Điều kiện có thể biểu diễn rõ trong SQL | Kiểm tra affected rows; nhiều ngày vẫn cần transaction |
| synchronized | Trạng thái trong cùng JVM/monitor | Không bảo vệ nhiều instance hoặc writer ngoài |
| Chỉ @Transactional | Gom thay đổi thành giao dịch | Không tự loại mọi race ở isolation đang dùng |

Không chọn bằng khẩu hiệu “pessimistic an toàn hơn mọi trường hợp”. Cần test đúng mô hình cạnh tranh và đo thời gian chờ.

### 25.14. Redis soft-lock thay vì chỉ DB lock hoặc cache trong JVM

**Vì sao giữ cả Redis và DB:** Redis loại sớm yêu cầu trùng của cùng user; DB bảo vệ inventory giữa mọi user. Hai lớp giải quyết hai mục tiêu khác nhau.

**Đánh đổi:** thêm hạ tầng, lỗi kết nối và khoảng trống giữa trạng thái Redis–DB. DB rollback không xóa Redis key tự động.

**Chỉ DB vẫn có thể đúng:** nếu dùng khóa/ràng buộc và idempotency phù hợp. Redis là lựa chọn hỗ trợ trải nghiệm/chặn trùng, không phải điều kiện bắt buộc để xây booking đúng.

**Map trong JVM:** đơn giản cho demo, nhưng mất trạng thái khi restart và không chia sẻ giữa instance. Redis chia sẻ được nhưng cần kiểm tra tính nguyên tử của cả workflow.

### 25.15. OTP trong Redis thay vì PostgreSQL hoặc bộ nhớ ứng dụng

**Vì sao phù hợp:** OTP sống ngắn và có TTL; Redis thuận tiện cho expiry/cooldown.

**Đánh đổi:** mất Redis có thể làm OTP không còn hợp lệ; workflow nhiều lệnh vẫn có race. Mã OTP nhạy cảm nên cần hạn chế quyền truy cập và không log.

**PostgreSQL phù hợp:** muốn giảm dependency hoặc cần trạng thái OTP bền vững/audit; phải thiết kế expiry và dọn dữ liệu, không lưu mã rõ vô thời hạn.

**Bộ nhớ ứng dụng:** chỉ nên dùng trong test/demo đơn instance với giới hạn được chấp nhận.

### 25.16. JWT thay vì session phía server

**Vì sao phù hợp:** API hiện nhận Bearer token, access token có hạn và type riêng; chữ ký cho phép kiểm tra token không bị sửa.

**Đánh đổi:** thu hồi token, refresh rotation, rò rỉ credential và cập nhật quyền phải được xử lý rõ. Dự án vẫn tải user từ DB mỗi request, nên không có lợi ích “không cần DB” hoàn toàn.

**Session phù hợp:** web app muốn thu hồi phiên tập trung, quản lý thiết bị đăng nhập và chính sách server đơn giản; có thể dùng session store chung cho nhiều instance.

Không khẳng định JWT luôn an toàn hoặc scale tốt hơn session. Hai cách đều cần HTTPS, expiration và authorization đúng. Chọn JWT hiện tại là phù hợp hợp đồng API, không phải bằng chứng session là sai.

### 25.17. BCrypt thay vì SHA-256, mã hóa hoặc Argon2id

**Vì sao BCrypt đang dùng:** hỗ trợ salt và chi phí tính toán, tích hợp sẵn với PasswordEncoder của dự án; phù hợp kiểm tra mật khẩu một chiều.

**Vì sao không SHA-256 đơn thuần:** hash nhanh thuận lợi cho thử mật khẩu hàng loạt; thêm salt không biến hash nhanh thành password-hashing scheme phù hợp.

**Vì sao không mã hóa có thể giải mã:** login chỉ cần kiểm tra mật khẩu, không cần khôi phục plaintext; lộ khóa giải mã sẽ làm lộ toàn bộ mật khẩu.

**Đánh đổi với Argon2id:** BCrypt không phải lựa chọn tốt nhất mặc định cho mọi hệ thống mới. OWASP ưu tiên Argon2id cho thiết kế mới; BCrypt cần lưu ý giới hạn đầu vào 72 byte và cấu hình cost. Chọn/chuyển thuật toán cần benchmark và chiến lược nâng hash khi login, không thể chuyển hash cũ bằng cách giải mã. [OWASP Password Storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).

**Liên hệ dự án:** validation độ dài theo ký tự chưa tương đương giới hạn byte của BCrypt, đặc biệt với Unicode; cần kiểm thử riêng.

### 25.18. Role + quyền theo dữ liệu thay vì chỉ kiểm tra role

**Vì sao phù hợp:** nhân viên khách sạn A và B đều có ROLE_STAFF nhưng không cùng phạm vi tài nguyên. Kiểm tra hotel/ownership bảo vệ trường hợp người dùng tự đổi ID.

**Đánh đổi:** thêm query/logic, phải áp dụng nhất quán cho list, detail và mutation. Kiểm tra mỗi endpoint riêng dễ bỏ sót nếu không có test ma trận.

**Chỉ role phù hợp:** tài nguyên thực sự dùng chung cho cả vai trò. Không suy từ “UI chỉ hiện hotel A” rằng API đã được bảo vệ.

### 25.19. @Transactional thay vì TransactionTemplate

Hai cách đều dùng transaction manager; TransactionTemplate không tạo mức ACID cao hơn annotation.

**Annotation phù hợp:** service có ranh giới giao dịch rõ và được gọi qua Spring proxy; code nghiệp vụ ngắn, ít boilerplate.

**TransactionTemplate phù hợp ở dự án:** scheduler cần giao dịch cho từng booking và IPN cần bắt lỗi cả khi commit. Biên execute giúp đặt catch ngoài transaction rõ ràng.

**Đánh đổi:** template gắn logic trực tiếp với API transaction của Spring. Annotation gọn hơn nhưng dễ bị hiểu sai ở self-invocation hoặc khi catch nuốt lỗi.

**Không dùng transaction quá rộng:** giữ transaction xuyên gọi SMTP/mạng chậm có thể giữ connection/lock lâu. Không tách quá nhỏ đến mức hoàn kho commit nhưng đổi trạng thái booking thất bại.

### 25.20. IPN thay vì dựa vào Return URL

**Vì sao phù hợp:** browser có thể đóng, mất kết nối hoặc tự thay query string. Callback có chữ ký và đối chiếu amount/reference là cơ sở để xử lý trạng thái thanh toán phía server.

**Đánh đổi:** IPN có thể đến muộn/lặp, cần idempotency, log đối soát và handling lỗi. Không bảo đảm callback chỉ gửi đúng một lần.

**Return URL vẫn cần:** giúp hiển thị trạng thái và điều hướng người dùng; phải lấy trạng thái chính thức từ backend. Không dùng màn hình “thành công” làm bằng chứng đã thu tiền.

Chọn VNPay Sandbox trong dự án là lựa chọn tích hợp có sẵn để học luồng payment; chưa có phân tích phí, độ phủ hay SLA để kết luận VNPay hơn mọi cổng khác.

### 25.21. Event AFTER_COMMIT + async thay vì gửi email trực tiếp hoặc message broker

**Vì sao phù hợp:** tách booking khỏi nội dung gửi thông báo, tránh gửi xác nhận trước khi DB commit, giảm thời gian chờ SMTP của request.

**Đánh đổi:** event/task trong bộ nhớ có thể mất khi app chết; queue executor hữu hạn; async không bảo đảm gửi thành công.

**Gửi đồng bộ phù hợp:** nghiệp vụ thực sự cần kết quả ngay, thời gian gọi được giới hạn và không giữ transaction dài ngoài ý muốn.

**Broker/outbox phù hợp:** cần retry bền vững, audit delivery và chịu lỗi qua restart. Đổi lại phải vận hành worker/broker, deduplicate và quan sát backlog. Outbox và broker không phải hai tên của cùng một cơ chế: outbox giải quyết ghi event cùng transaction DB; broker vận chuyển message.

### 25.22. Scheduler quét DB thay vì Redis expiry event hoặc delayed queue

**Vì sao phù hợp:** booking.holdExpiresAt nằm trong DB và có thể tìm lại sau restart; job đơn giản, đọc lại trạng thái dưới khóa trước khi hoàn kho.

**Đánh đổi:** hết hạn nghiệp vụ và lúc job dọn có thể lệch tới chu kỳ quét cộng thời gian chờ xử lý; backlog có thể làm chậm hơn. Cần index, batch và theo dõi lag khi dữ liệu lớn.

**Redis expiry event:** không nên mặc định coi là hàng đợi bền vững; mất subscriber có thể bỏ lỡ sự kiện.

**Delayed queue phù hợp:** muốn giảm quét hoặc lập lịch số lượng lớn, nhưng vẫn phải đọc lại DB và chống xử lý trùng. Không thể bỏ kiểm tra trạng thái chỉ vì message đã đến.

### 25.23. Flyway thay vì Hibernate ddl-auto=update hoặc sửa DB thủ công

**Vì sao phù hợp:** schema có lịch sử có thể review và áp dụng lặp lại giữa môi trường. JPA validate kiểm tra mapping; migration quản lý thay đổi.

**Đánh đổi:** phải viết SQL, quản lý checksum và quyền migration; migration sai cần kế hoạch sửa chứ không chỉ đổi entity.

**ddl-auto=create/update:** có thể tiện cho prototype hoặc DB test bỏ được, nhưng không thay quy trình schema production có kiểm soát.

**Sửa thủ công:** hữu ích trong xử lý sự cố có kiểm soát, sau đó phải phản ánh vào migration để tránh schema drift.

**Bài học thật từ dự án:** DB local lỗi V9 vì user thiếu quyền bảng hotel, trong khi test DB mới chạy được. Đó là khác biệt quyền/môi trường. Không tắt Flyway hay xóa DB để che lỗi; phân tách tài khoản migration có quyền DDL và runtime có quyền tối thiểu là hướng thiết kế phù hợp.

### 25.24. Testcontainers thay vì chỉ Mockito hoặc H2

**Vì sao phù hợp:** bài toán cần kiểm chứng SQL, migration, FK và row lock thật của PostgreSQL cùng Redis. Mockito không thực thi các cơ chế đó.

**Đánh đổi:** cần Docker, khởi động chậm hơn unit test và có yêu cầu image/network.

**H2 phù hợp:** test nhanh cho một số trường hợp ít phụ thuộc dialect, nhưng không nên dùng kết quả H2 để khẳng định hành vi lock/PostgreSQL chính xác.

**Mockito vẫn cần:** test nhánh lỗi nhanh, không phụ thuộc hạ tầng. Bộ test tốt kết hợp nhiều mức, không chọn một công cụ thay toàn bộ.

### 25.25. Docker Compose thay vì cài tay hoặc Kubernetes

**Vì sao phù hợp:** mô tả app/PostgreSQL/Redis, network và volume trong cùng cấu hình, giúp dựng môi trường dev dễ lặp lại.

**Đánh đổi:** phải hiểu volume, hostname trong container và quản lý secrets; Compose không tự cung cấp hệ thống HA và vận hành cluster đầy đủ.

**Cài tay phù hợp:** nhu cầu đơn giản, hạ tầng đã được quản lý sẵn. **Kubernetes phù hợp:** yêu cầu orchestration nhiều node, rollout/scale và đội có khả năng vận hành tương ứng; không cần thêm chỉ để làm CV đẹp hơn.

### 25.26. Tự kiểm tra khả năng bảo vệ quyết định

Với mỗi lựa chọn, hãy viết một đoạn trả lời đủ bốn ý:

1. Yêu cầu cụ thể nào trong booking khiến lựa chọn này hữu ích?
2. Chi phí hoặc rủi ro nào được chấp nhận?
3. Có phương án hợp lệ nào khác, và khi nào đổi?
4. Dùng test/metric nào để xác minh quyết định?

Ba bài tập:

- So sánh pessimistic lock và conditional UPDATE trên cùng fixture/phân bố tải; ghi cả độ đúng, p95 và lock wait.
- Thiết kế session store thay JWT, chỉ rõ cách logout/khóa tài khoản/multi-instance thay đổi.
- Thiết kế outbox thay event trong bộ nhớ; mô tả crash trước commit, sau commit và sau gửi nhưng trước đánh dấu đã gửi.

**Tránh học thuộc:** “Redis nhanh nên dùng”, “JWT bảo mật hơn”, “PostgreSQL mạnh hơn”, “microservices scale tốt hơn”. Một câu trả lời tốt luôn kèm điều kiện và bằng chứng.


## Phụ lục — Thứ tự đọc code

Các đường dẫn sau tính từ src/main/java/com/hotel/booking/:

1. HotelBookingApplication.java
2. config/SecurityConfig.java
3. security/JwtAuthenticationFilter.java và JwtTokenProvider.java
4. auth/AuthController.java và AuthService.java
5. otp/OtpService.java
6. inventory/entity/ và inventory/service/
7. availability/repository/RoomAvailabilityRepository.java
8. availability/service/AvailabilityService.java
9. booking/service/RoomLockService.java và BookingService.java
10. booking/service/BookingExpirationScheduler.java
11. security/HotelAccess.java
12. payment/service/PaymentService.java và VNPayGatewayService.java
13. notification/event/NotificationEventListener.java
14. notification/NotificationService.java và EmailService.java
15. admin/, report/, common/exception/
16. src/main/resources/db/migration/ (tính từ root repository)
17. src/test/java/com/hotel/booking/ (tính từ root repository)

## Phụ lục — Thuật ngữ ngắn

| Thuật ngữ | Nghĩa trong ngữ cảnh dự án |
|---|---|
| Invariant | Điều kiện luôn phải giữ, ví dụ tồn phòng không âm |
| Race condition | Kết quả sai phụ thuộc cách các thao tác xen kẽ |
| Atomic | Không bị quan sát như nhiều bước dở dang trong phạm vi bảo đảm |
| Idempotent | Gọi lặp không tạo thêm tác động nghiệp vụ |
| Persistence context | Nơi ORM theo dõi entity managed |
| Dirty checking | Tự phát hiện entity thay đổi để flush |
| Proxy | Đối tượng trung gian áp dụng transaction/security/async |
| Backpressure | Kiểm soát lượng việc vào khi consumer xử lý không kịp |
| Retry | Thử lại lỗi có khả năng tạm thời |
| Compensation | Hành động bù cho tác động ngoài đã xảy ra |
| Observability | Khả năng hiểu trạng thái từ log/metrics/trace |
| Regression test | Test bảo vệ lỗi đã sửa khỏi tái xuất hiện |

