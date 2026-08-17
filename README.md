# Hotel Booking System

Skeleton ban dau cua he thong dat phong khach san (xem chi tiet thiet ke trong
`hotel-booking-design.md`).

## Chay local (khong Docker)

Yeu cau: Java 21, Maven, Postgres va Redis chay san o localhost (hoac dung
lenh duoi day de bat rieng 2 service nay bang Docker).

```bash
docker compose up -d postgres redis
mvn spring-boot:run
```

App chay o `http://localhost:8080`. Kiem tra: `GET /actuator/health`.

## Chay toan bo bang Docker Compose

```bash
cp .env   # dien GMAIL_APP_PASSWORD, VNPAY_TMN_CODE... neu can dung tinh nang do
docker compose up --build
```

## Cau truc thu muc

```
src/main/java/com/hotel/booking/
  HotelBookingApplication.java
  config/        -> cau hinh Security, Redis, Async, OpenAPI...
  common/        -> exception handler, response wrapper dung chung
src/main/resources/
  application.yml
  application-docker.yml
  db/migration/  -> Flyway migration (V1, V2, ...)
```

## Buoc tiep theo

Theo dung thu tu trong tai lieu thiet ke:
1. Entity & migration cho Inventory (Hotel, RoomType, Room, User, Role)
2. Auth + OTP qua Gmail
3. Availability Matrix
4. Booking & Locking Mechanism (trong tam)
5. Tich hop thanh toan VNPay
6. Thong bao tu dong + Dashboard + Report
7. Test, Actuator, hoan thien Docker
