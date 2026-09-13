# Hotel Booking System

Hệ thống đặt phòng khách sạn trực tuyến, gồm backend Java Spring Boot và frontend Next.js.

## Tổng quan

- Backend: Spring Boot 3.3.4, Java 21, Maven
- Frontend: Next.js 14, React 18, TypeScript, Tailwind CSS
- Database: PostgreSQL
- Cache: Redis
- Mail/OTP: Gmail SMTP + Thymeleaf
- Payment: VNPay Sandbox
- Deployment: Docker Compose

## Tính năng chính

- Tìm kiếm và kiểm tra phòng trống theo ngày, số khách và khách sạn
- Đặt phòng và giữ phòng tạm thời để tránh trùng lặp
- Xác thực người dùng bằng JWT và OTP qua email
- Quản lý khách sạn, hạng phòng, loại phòng và hình ảnh
- Dashboard quản trị cho admin/staff
- Integration với VNPay Sandbox và gửi email thông báo

## Cấu trúc repo

```text
hotel-booking/
├── src/                          # Backend Spring Boot
│   ├── main/
│   └── test/
├── hotel-booking-frontend/       # Frontend Next.js
│   ├── src/
│   └── package.json
├── .gitignore
├── .env.example
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── README.md
└── ...
```

## Yêu cầu môi trường

- JDK 21+
- Maven 3.9+
- Node.js 18+
- Docker + Docker Compose

## Khởi chạy nhanh

### 1. Backend

```bash
mvn clean install
mvn spring-boot:run
```

### 2. Frontend

```bash
cd hotel-booking-frontend
npm install
npm run dev
```

### 3. Với Docker

```bash
docker compose up --build
```

## Môi trường

Sao chép file `.env.example` thành `.env` và điền thông tin cần thiết trước khi chạy ứng dụng.

Các biến quan trọng có thể bao gồm:

- database connection
- JWT secret
- Gmail SMTP
- VNPay config
- Redis URL

## Kiểm thử

```bash
mvn test
```

## Liên kết

- Frontend: http://localhost:3000
- Backend: http://localhost:8080
- Health check: http://localhost:8080/actuator/health

## Ghi chú

- Không commit file chứa bí mật, các file `.env` hoặc khóa riêng.
- Kiểm tra và cập nhật `.gitignore` khi thêm thư mục mới hoặc công cụ mới vào dự án.

