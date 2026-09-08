# 🏨 Hotel Booking System (Hệ Thống Đặt Phòng Khách Sạn Trực Tuyến)

> Hệ thống đặt phòng khách sạn trực tuyến toàn diện (Full-stack) xây dựng trên nền tảng **Spring Boot 3 (Java 21)** và **Next.js 14 (TypeScript)**, tích hợp cơ chế chống trùng lặp phòng (**Distributed Locking / Concurrency Control**), cổng thanh toán **VNPay Sandbox**, xác thực **OTP qua Gmail SMTP**, thông báo **Zalo ZNS** và **Admin/Staff Dashboard** quản trị chuyên nghiệp.

---

## 🌟 Tính Năng Nổi Bật (Key Features)

### 1. 🔍 Tìm Kiếm & Kiểm Tra Tình Trạng Phòng (Availability Matrix)
- Tra cứu danh sách khách sạn và hạng phòng theo địa điểm, khoảng ngày check-in / check-out và số lượng khách.
- **Availability Matrix** tính toán chính xác số lượng phòng còn trống theo từng ngày trong tương lai.
- Tối ưu hóa truy vấn và tốc độ phản hồi với bộ nhớ đệm **Redis**.

### 2. ⚡ Giữ Phòng & Chống Đặt Trùng (Locking Mechanism & Concurrency Control)
- **Cơ chế giữ phòng tạm thời (Hold Room - 10 phút)**: Khi khách hàng tiến hành thanh toán, số lượng phòng được khóa tạm thời để tránh tình trạng nhiều người cùng đặt 1 phòng cuối cùng (Overbooking).
- **Background Scheduled Job**: Tự động quét và hoàn trả phòng về kho nếu đơn đặt phòng quá hạn thanh toán.
- Bảo vệ toàn vẹn dữ liệu với **Database Transactions & Concurrency Locks**.

### 3. 🔐 Xác Thực & Bảo Mật Toàn Diện (Auth & Security)
- Phân quyền theo vai trò (**RBAC**): `ROLE_GUEST`, `ROLE_STAFF`, `ROLE_ADMIN`.
- Cấp phát và luân chuyển mã xác thực **JWT (Access Token & Refresh Token)**.
- Đăng ký tài khoản và kích hoạt bảo mật qua **Mã OTP gửi về Gmail** (giới hạn thời gian TTL, cooldown chống spam).
- **Kiến trúc BFF (Backend-For-Frontend)**: Frontend Next.js lưu trữ Token trong `httpOnly Cookie` an toàn, ngăn chặn hoàn toàn nguy cơ tấn công XSS.

### 4. 💳 Tích Hợp Cổng Thanh Toán VNPay Sandbox
- Tạo URL thanh toán VNPay chuẩn mã hóa HMAC-SHA512.
- Xử lý phản hồi thanh toán tức thì qua **Return URL** và xử lý webhook **IPN** bảo đảm tính đồng bộ.
- Ghi log lịch sử giao dịch thanh toán minh bạch, phục vụ đối soát.

### 5. 📬 Thông Báo Tự Động Đa Kênh (Omnichannel Notifications)
- Gửi email xác nhận đặt phòng, mã vé điện tử và hóa đơn thanh toán tự động qua **Thymeleaf HTML Email Template**.
- Tích hợp gửi tin nhắn chăm sóc khách hàng qua **Zalo Notification Service (ZNS)**.

### 6. 📊 Dashboard Quản Trị & Nghiệp Vụ Nhân Viên (Admin & Staff Portal)
- **Admin Dashboard**: Thống kê doanh thu, số lượng đơn đặt phòng, tỷ lệ lấp đầy phòng (Occupancy Rate) trực quan bằng biểu đồ tương tác (**Recharts**).
- **Quản lý Inventory**: Thêm mới/chỉnh sửa khách sạn, hạng phòng, phòng vật lý, tiện ích (Amenities), thư viện ảnh HD.
- **Staff Portal**: Hỗ trợ lễ tân thực hiện nghiệp vụ Check-in, Check-out, tra cứu nhanh thông tin khách hàng.

---

## 🛠️ Công Nghệ Sử Dụng (Tech Stack)

### Backend
- **Core**: Java 21, Spring Boot 3.3.4
- **Database & Migration**: PostgreSQL 16, Flyway Migration (V1 -> V10)
- **Caching & Concurrency**: Redis 7, Spring Data Redis
- **Security**: Spring Security, JJWT (io.jsonwebtoken 0.12.6), BCrypt
- **Email & Notification**: Spring Boot Starter Mail (Gmail SMTP), Thymeleaf
- **Monitoring & Metrics**: Spring Boot Actuator, Prometheus
- **Testing**: JUnit 5, Mockito, Testcontainers (PostgreSQL & Redis)

### Frontend
- **Framework**: Next.js 14 (App Router), React 18
- **Language**: TypeScript
- **Styling**: Tailwind CSS, PostCSS, Lucide/Heroicons
- **Data Visualization**: Recharts

### DevOps & Infrastructure
- **Containerization**: Docker, Docker Compose
- **Web Server / Reverse Proxy**: Next.js BFF, Spring Boot Embedded Tomcat

---

## 📁 Cấu Trúc Thư Mục Dự Án (Project Structure)

```
hotel-booking/
├── .env                                  # Biến môi trường cho Backend & Docker
├── docker-compose.yml                    # Thiết lập Docker Compose (Postgres, Redis, Backend)
├── Dockerfile                            # Dockerfile đóng gói Backend Spring Boot
├── pom.xml                               # Cấu hình Maven Backend
├── src/                                  # Mã nguồn Spring Boot Backend
│   ├── main/
│   │   ├── java/com/hotel/booking/
│   │   │   ├── admin/                    # Controller & Service quản trị Admin Dashboard
│   │   │   ├── auth/                     # Xác thực JWT, Register, Login
│   │   │   ├── availability/             # Quản lý Availability Matrix & tìm kiếm phòng
│   │   │   ├── booking/                  # Xử lý đơn đặt phòng & cơ chế Lock/Hold
│   │   │   ├── common/                   # Base Response, Exception Handler dùng chung
│   │   │   ├── config/                   # Cấu hình Security, Redis, Async, OpenAPI
│   │   │   ├── inventory/                # Quản lý Khách sạn, Hạng phòng, Phòng, Tiện ích
│   │   │   ├── notification/             # Gửi Email (Thymeleaf) & Zalo ZNS
│   │   │   ├── otp/                      # Xử lý tạo, gửi và xác minh mã OTP
│   │   │   ├── payment/                  # Tích hợp cổng thanh toán VNPay
│   │   │   ├── report/                   # Dịch vụ báo cáo số liệu, doanh thu
│   │   │   ├── security/                 # Bộ lọc JWT Filter, UserDetailsService
│   │   │   └── user/                     # Quản lý tài khoản, User Entity, Role
│   │   └── resources/
│   │       ├── application.yml           # Cấu hình ứng dụng chính
│   │       ├── application-docker.yml    # Cấu hình chạy trong môi trường Docker
│   │       ├── db/migration/             # Scripts Flyway Migration (V1 -> V10)
│   │       └── templates/mail/           # Giao diện Email HTML (Thymeleaf)
│   └── test/                             # Unit tests & Integration tests (Testcontainers)
│
└── hotel-booking-frontend/               # Mã nguồn Frontend Next.js 14
    ├── .env.local                        # Cấu hình API URL cho Frontend
    ├── package.json                      # Dependencies và scripts chạy Frontend
    ├── tailwind.config.js                # Cấu hình giao diện Tailwind CSS
    └── src/
        ├── app/                          # Next.js App Router (Pages & BFF API Routes)
        │   ├── account/                  # Trang hồ sơ & lịch sử đặt phòng của khách
        │   ├── admin/                    # Trang Dashboard quản trị cho Admin
        │   ├── api/auth/                 # Next.js Route Handlers (BFF httpOnly Cookie)
        │   ├── book/                     # Trang xác nhận và thanh toán phòng
        │   ├── hotels/                   # Trang chi tiết khách sạn & chọn phòng
        │   ├── login/ & register/        # Trang đăng nhập, đăng ký
        │   ├── search/                   # Trang tìm kiếm và lọc phòng
        │   ├── staff/                    # Cổng nghiệp vụ lễ tân/nhân viên
        │   └── verify-otp/               # Giao diện nhập mã OTP kích hoạt tài khoản
        ├── components/                   # Các UI components tái sử dụng
        └── lib/api/                      # API Client, TypeScript DTOs & Endpoints
```

---

## ⚙️ Yêu Cầu Môi Trường (Prerequisites)

Để chạy dự án ở môi trường cục bộ, bạn cần chuẩn bị:
- **Java**: JDK 21 trở lên
- **Maven**: 3.9.x trở lên
- **Node.js**: 18.x trở lên & **npm**
- **Docker & Docker Compose**: Khuyến nghị để chạy nhanh Database & Redis

---

## 🚀 Hướng Dẫn Cài Đặt & Chạy Ứng Dụng (Getting Started)

### Cách 1: Chạy Nhanh Toàn Bộ Bằng Docker Compose (Khuyên dùng)

1. **Khởi tạo file cấu hình môi trường:**
   ```bash
   # Sao chép và điền các thông tin trong file .env ở thư mục gốc
   cp .env.example .env   # Hoặc kiểm tra file .env hiện có
   ```

2. **Khởi động các dịch vụ (PostgreSQL, Redis, Backend):**
   ```bash
   docker compose up --build -d
   ```

3. **Chạy Frontend Next.js:**
   ```bash
   cd hotel-booking-frontend
   npm install
   npm run dev
   ```

4. **Truy cập ứng dụng:**
   - 🌐 **Giao diện người dùng (Frontend)**: [http://localhost:3000](http://localhost:3000)
   - 🔌 **API Backend**: [http://localhost:8080](http://localhost:8080)
   - 💓 **Health Check Backend**: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

---

### Cách 2: Chạy Thủ Công Từng Phần (Local Development)

#### Bước 1: Khởi động Database (PostgreSQL) & Cache (Redis)
Bạn có thể sử dụng Docker Compose để bật riêng 2 service này:
```bash
docker compose up -d postgres redis
```

#### Bước 2: Chạy Backend (Spring Boot)
1. Đảm bảo cấu hình biến môi trường `$env:JAVA_HOME` trỏ tới **JDK 21**.
2. Thiết lập thông tin kết nối trong `src/main/resources/application.yml` hoặc file `.env`.
3. Chạy lệnh:
```bash
# Windows PowerShell
$env:JAVA_HOME="C:\Program Files\Java\jdk-21.0.12"  # (Thay bằng đường dẫn JDK 21 của bạn)
mvn spring-boot:run
```
> Khi Backend khởi động, **Flyway** sẽ tự động khởi tạo cơ sở dữ liệu và nạp dữ liệu mẫu (Hotels, Rooms, Images, Availability) từ các script `V1` đến `V10`.

#### Bước 3: Chạy Frontend (Next.js)
```bash
cd hotel-booking-frontend

# Cài đặt thư viện phụ thuộc
npm install

# Khởi động máy chủ phát triển
npm run dev
```
Mở trình duyệt tại [http://localhost:3000](http://localhost:3000) để trải nghiệm.

---

## 🔑 Biến Môi Trường (Environment Variables)

### Backend (`.env` / `application.yml`)
| Tên Biến | Giá Trị Mẫu | Mô Tả |
| :--- | :--- | :--- |
| `DB_NAME` | `hotel_booking` | Tên Database PostgreSQL |
| `DB_USERNAME` | `admin` | Tên người dùng kết nối Database |
| `DB_PASSWORD` | `admin123` | Mật khẩu Database |
| `JWT_SECRET` | *(chuỗi bí mật >= 32 ký tự)* | Khóa bí mật dùng để ký và giải mã JWT Token |
| `GMAIL_USERNAME` | `your-email@gmail.com` | Tài khoản Gmail dùng để gửi mail thông báo & OTP |
| `GMAIL_APP_PASSWORD` | `xxxx xxxx xxxx xxxx` | Mật khẩu ứng dụng (App Password) của Google Account |
| `VNPAY_TMN_CODE` | `RRBCHNFR` | Mã Website Merchant đăng ký tại VNPay Sandbox |
| `VNPAY_HASH_SECRET` | `OANTCWMKRO...` | Chuỗi bí mật tạo chữ ký dữ liệu thanh toán VNPay |
| `VNPAY_RETURN_URL` | `http://localhost:8080/api/payments/vnpay/return` | URL VNPay chuyển hướng về sau khi thanh toán |
| `CORS_ALLOWED_ORIGINS`| `http://localhost:3000` | Danh sách URL Frontend được phép gọi API |

### Frontend (`hotel-booking-frontend/.env.local`)
| Tên Biến | Giá Trị Mẫu | Mô Tả |
| :--- | :--- | :--- |
| `NEXT_PUBLIC_API_URL` | `http://localhost:8080` | Đường dẫn gốc tới máy chủ Backend API |

---

## 📡 Danh Sách API Endpoints Chính (Core API Reference)

| Nhóm Chức Năng | Phương Thức | Endpoint | Mô Tả | Quyền Hạn |
| :--- | :--- | :--- | :--- | :--- |
| **Authentication** | `POST` | `/api/auth/register` | Đăng ký tài khoản mới | Public |
| | `POST` | `/api/auth/login` | Đăng nhập lấy JWT Access/Refresh Token | Public |
| | `POST` | `/api/auth/verify-otp` | Xác thực mã OTP gửi về Email | Public |
| | `POST` | `/api/auth/resend-otp` | Gửi lại mã OTP | Public |
| | `POST` | `/api/auth/refresh-token` | Làm mới Access Token bằng Refresh Token | Public |
| **Inventory** | `GET` | `/api/hotels` | Lấy danh sách tất cả khách sạn | Public |
| | `GET` | `/api/hotels/{id}` | Lấy thông tin chi tiết khách sạn kèm ảnh HD | Public |
| | `GET` | `/api/hotels/{id}/room-types` | Danh sách các hạng phòng của khách sạn | Public |
| **Availability** | `GET` | `/api/availability/search` | Tìm kiếm phòng trống theo ngày và số khách | Public |
| **Booking** | `POST` | `/api/bookings/hold` | Tạo đơn đặt phòng và giữ chỗ tạm thời (10p) | `GUEST`, `STAFF`, `ADMIN` |
| | `GET` | `/api/bookings/{id}` | Xem chi tiết thông tin đơn đặt phòng | `GUEST`, `STAFF`, `ADMIN` |
| | `GET` | `/api/bookings/my-bookings` | Danh sách đơn đặt phòng của tài khoản đang đăng nhập | `GUEST` |
| | `POST` | `/api/bookings/{id}/cancel`| Hủy đơn đặt phòng | `GUEST`, `STAFF`, `ADMIN` |
| **Payment** | `POST` | `/api/payments/vnpay/create-url` | Tạo đường dẫn thanh toán qua VNPay Sandbox | `GUEST` |
| | `GET` | `/api/payments/vnpay/return` | Nhận kết quả phản hồi từ VNPay | Public |
| **Admin & Report** | `GET` | `/api/admin/dashboard/stats` | Báo cáo doanh thu, số đơn và tỷ lệ lấp đầy | `ADMIN` |
| | `GET` | `/api/admin/reports/revenue` | Báo cáo chi tiết doanh thu theo mốc thời gian | `ADMIN` |
| **System** | `GET` | `/actuator/health` | Kiểm tra tình trạng hoạt động (Healthcheck) | Public |

---

## 🧪 Kiểm Thử (Testing)

Chạy bộ kiểm thử tự động (Unit & Integration Tests) trên Backend:
```bash
# Chạy toàn bộ test với Maven
mvn test
```
> Dự án sử dụng **Testcontainers** để tự động khởi tạo môi trường container PostgreSQL và Redis độc lập khi chạy Integration Tests, đảm bảo tính chính xác và không làm ảnh hưởng dữ liệu thực tế.

---

## 👥 Đóng Góp & Bản Quyền

Dự án được xây dựng với mục tiêu cung cấp giải pháp đặt phòng khách sạn chuẩn mực, tối ưu hiệu năng và bảo mật cao. Mọi đóng góp (Pull Request / Issue) đều được hoan nghênh!
