# Hotel Booking · Frontend

Giao diện đặt phòng và vận hành khách sạn dùng Next.js 14 App Router, React 18, TypeScript và Tailwind CSS. Xem [README gốc](../README.md) để khởi động backend, PostgreSQL và Redis.

## Khởi chạy

Từ thư mục `hotel-booking-frontend`:

```sh
npm ci
npm run dev
```

Mở [localhost:3000](http://localhost:3000). Frontend mặc định kết nối backend tại `http://localhost:8080`. Nếu địa chỉ backend khác, tạo `.env.local` trong thư mục frontend và thêm:

```dotenv
NEXT_PUBLIC_API_URL=http://localhost:8080
```

Thay URL trong ví dụ bằng địa chỉ gốc của backend, sau đó khởi động lại tiến trình dev. Khi tạo bản production, đặt giá trị trước khi chạy `npm run build`.

## Các trang chính

| Đường dẫn | Chức năng |
| --- | --- |
| `/hotels`, `/search` | Xem khách sạn và tìm phòng trống |
| `/register`, `/verify-otp`, `/login` | Đăng ký, xác minh email và đăng nhập |
| `/book`, `/book/[id]/payment` | Xem đơn đặt phòng và thanh toán |
| `/staff` | Lịch đặt phòng, check-in/check-out, phòng và đặt phòng tại quầy |
| `/admin` | Tổng quan vận hành, danh mục phòng, người dùng, giao dịch và báo cáo |

## Cách gọi API

- [`src/lib/api/endpoints.ts`](src/lib/api/endpoints.ts) nhóm các lời gọi API theo nghiệp vụ. Kiểu dữ liệu nằm trong [`types.ts`](src/lib/api/types.ts).
- [`src/app/api/auth`](src/app/api/auth) chuyển yêu cầu xác thực đến Spring Boot. Next.js giữ token trong cookie `HttpOnly`; các route trung gian đính kèm access token khi gọi backend.
- [`src/middleware.ts`](src/middleware.ts) xử lý điều hướng theo phiên và vai trò. Backend xác thực chữ ký JWT và kiểm tra quyền đối với dữ liệu được yêu cầu.

## Kiểm tra và chạy bản build

```sh
npm run lint
npm run build
npm run start
```
