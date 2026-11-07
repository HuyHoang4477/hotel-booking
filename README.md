<div align="center">

# Hotel Booking

**Hệ thống tìm kiếm, đặt phòng và vận hành khách sạn**

Java 21 · Spring Boot 3.3 · Next.js 14 · PostgreSQL 16 · Redis 7

[Khởi chạy](#khởi-chạy) · [Cấu hình](#cấu-hình) · [API](#api) · [Kiểm thử](#kiểm-thử)

</div>

## Tính năng

| Vai trò | Tác vụ |
| --- | --- |
| **Khách** | Xem khách sạn, tìm phòng theo ngày lưu trú, số khách và số phòng. Đăng ký qua OTP email, giữ phòng, thanh toán VNPay Sandbox và theo dõi đặt phòng. |
| **Nhân viên** | Xem lịch đặt phòng của khách sạn được phân công, tạo đơn tại quầy, thực hiện check-in/check-out và cập nhật trạng thái phòng. |
| **Quản trị viên** | Quản lý khách sạn, hạng phòng, phòng, tài khoản và phân công nhân viên. Theo dõi đơn đặt phòng, giao dịch và tỷ lệ lấp đầy. |

Đơn trực tuyến giữ phòng trong **10 phút** theo cấu hình mặc định. Tác vụ định kỳ giải phóng lượt giữ đã hết hạn. Backend xác nhận kết quả thanh toán qua **IPN có chữ ký** từ VNPay, sau đó gửi thông báo qua email.

## Kiến trúc

```text
Trình duyệt → Next.js → Spring Boot REST API
                              ├── PostgreSQL / Flyway: dữ liệu và migration
                              ├── Redis: OTP và khóa giữ phòng
                              ├── Gmail SMTP: email OTP và thông báo
                              └── VNPay Sandbox: thanh toán và IPN
```

Next.js lưu access token và refresh token trong cookie `HttpOnly`. Spring Security xác thực JWT và kiểm tra quyền truy cập tài nguyên ở backend.

| Đường dẫn | Nội dung |
| --- | --- |
| [`src/main/java/com/hotel/booking`](src/main/java/com/hotel/booking) | API và nghiệp vụ xác thực, phòng trống, đặt phòng, thanh toán và quản trị |
| [`src/main/resources/db/migration`](src/main/resources/db/migration) | Migration Flyway và dữ liệu mẫu |
| [`src/test`](src/test) | Kiểm thử backend |
| [`hotel-booking-frontend`](hotel-booking-frontend) | Giao diện Next.js App Router và lớp trung gian gọi API |

## Khởi chạy

Chạy các lệnh backend từ thư mục gốc. Chuẩn bị Docker có Compose, Node.js 18.17+ và npm. Nếu chạy backend trực tiếp, cài thêm **JDK 21** và **Maven 3.9+**.

### 1. Tạo cấu hình

```powershell
Copy-Item .env.example .env
```

Trên Bash, dùng `cp .env.example .env`. Mở `.env` và đặt thông tin PostgreSQL cùng `JWT_SECRET` trước khi khởi động. Xem [bảng cấu hình](#cấu-hình) để bật email và thanh toán.

### 2. Chạy backend và dịch vụ dữ liệu

```sh
docker compose up -d --build
docker compose ps
```

Compose khởi động **Spring Boot, PostgreSQL và Redis**. Flyway tạo schema và nạp dữ liệu mẫu khi khởi động với cơ sở dữ liệu mới. Tài khoản đăng ký có quyền khách. Để dùng trang quản trị, cần có tài khoản ADMIN được cấp quyền trước.

Nếu muốn chạy Spring Boot trực tiếp để phát triển, khởi động riêng các dịch vụ dữ liệu rồi chạy Maven. Bắt đầu theo cách này khi container `app` chưa chạy để tránh trùng cổng 8080.

```sh
docker compose up -d --wait postgres redis
mvn spring-boot:run
```

### 3. Chạy frontend

Mở terminal khác và chạy:

```sh
cd hotel-booking-frontend
npm ci
npm run dev
```

| Dịch vụ | Địa chỉ mặc định |
| --- | --- |
| Giao diện | [localhost:3000](http://localhost:3000) |
| Kiểm tra backend | [localhost:8080/actuator/health](http://localhost:8080/actuator/health) |
| Danh sách khách sạn | [localhost:8080/api/hotels](http://localhost:8080/api/hotels) |

## Cấu hình

Đặt biến backend trong `.env` ở thư mục gốc. Khi chạy Spring Boot bằng Maven, ứng dụng đọc file này từ thư mục làm việc hiện tại.

| Biến | Cách dùng |
| --- | --- |
| `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | Tên cơ sở dữ liệu và thông tin kết nối PostgreSQL |
| `DB_HOST`, `DB_PORT`, `REDIS_HOST`, `REDIS_PORT` | Dùng khi chạy backend trực tiếp. Profile Docker dùng tên dịch vụ `postgres` và `redis` trong mạng Compose. |
| `JWT_SECRET` | Khóa ngẫu nhiên dài tối thiểu 32 byte |
| `GMAIL_USERNAME`, `GMAIL_APP_PASSWORD` | Tài khoản Gmail và App Password để gửi OTP và thông báo |
| `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, `VNPAY_RETURN_URL` | Thông tin merchant Sandbox và URL chuyển hướng trình duyệt sau thanh toán |
| `CORS_ALLOWED_ORIGINS` | Origin được phép gọi backend trực tiếp, mặc định `http://localhost:3000` |

Frontend mặc định gọi `http://localhost:8080`. Nếu backend dùng địa chỉ khác, đặt `NEXT_PUBLIC_API_URL` theo [README frontend](hotel-booking-frontend/README.md). Để thử luồng thanh toán đầy đủ, VNPay Sandbox cần gọi được `GET /api/payments/vnpay/ipn` trên backend. Giữ thông tin xác thực trong các file môi trường cục bộ. Nếu chưa cấu hình Gmail, dùng `GET /api/hotels` để kiểm tra backend vì health check cũng kiểm tra kết nối SMTP.

## API

| Phương thức và đường dẫn | Mô tả |
| --- | --- |
| `GET /api/hotels` | Liệt kê khách sạn |
| `GET /api/availability/search` | Tìm phòng trống. Dùng `checkIn` và `checkOut` dạng `YYYY-MM-DD`, kèm `guests`, `rooms` và `hotelId` khi cần. |
| `POST /api/auth/register` | Đăng ký tài khoản và bắt đầu xác minh email |
| `POST /api/bookings/hold` | Giữ phòng cho tài khoản khách |
| `GET /api/bookings/me` | Xem các đơn đặt phòng của khách đang đăng nhập |
| `POST /api/payments/bookings/{bookingId}/create` | Tạo giao dịch VNPay cho đơn đang giữ |
| `GET /api/reports/occupancy` | Xem báo cáo tỷ lệ lấp đầy với quyền quản trị |

Khi gọi trực tiếp API yêu cầu đăng nhập, gửi header `Authorization: Bearer <access_token>`.

## Kiểm thử

| Lệnh | Thư mục | Kiểm tra |
| --- | --- | --- |
| `mvn test` | Gốc | Unit test backend |
| `mvn verify` | Gốc | Unit test và kiểm thử tích hợp Testcontainers với PostgreSQL, Redis. Yêu cầu Docker đang chạy. |
| `npm run lint` | `hotel-booking-frontend` | ESLint cho frontend |
| `npm run build` | `hotel-booking-frontend` | Kiểm tra kiểu và tạo bản build Next.js |
