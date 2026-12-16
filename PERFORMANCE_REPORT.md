# Báo cáo hiệu năng Hotel Booking

Ngày đo: **31/10/2026**, giờ Việt Nam (UTC+7).

## 1. Kết luận từ số đo thực tế

**Hệ thống đã xử lý được 100 request đồng thời qua Next.js proxy trong 60 giây: 209,43 request/giây, p95 = 665,65 ms, không ghi nhận lỗi.** Đây là mức đồng thời cao nhất đã thử, chưa phải giới hạn tối đa hay cam kết vận hành lâu dài.

- Backend trực tiếp: throughput cao nhất quan sát được **395,23 request/giây**, tại 40 request đồng thời.
- Qua frontend production: throughput cao nhất quan sát được **247,53 request/giây**, tại 40 request đồng thời.
- Tăng lên 80–100 request đồng thời không tăng throughput; latency tăng. Đường xử lý đã có dấu hiệu chững throughput trong điều kiện đo này.
- Tổng cộng **75.768 request trong các stage, 0 lỗi**. Không tính request warm-up và kiểm tra ban đầu.
- Đây là API đọc: 80% tìm phòng, 20% danh sách khách sạn. **Chưa đo công suất đặt phòng, đăng nhập, OTP, thanh toán hoặc tải trang trong trình duyệt.**

Không thể kết luận “chịu được 100 người dùng” hay “đặt được 209 booking/giây”. Một người dùng có thể tạo nhiều request, có thời gian đọc trang và thực hiện nghiệp vụ ghi dữ liệu khác hẳn bài đo này.

## 2. Môi trường

| Thành phần | Thực tế khi đo |
|---|---|
| Host | Windows, Intel Core i5-11300H, 8 logical processors, khoảng 16 GB RAM |
| Backend | Java 21, Spring Boot 3.3.4, chạy `mvn spring-boot:run`, cổng 8080 |
| Frontend | Next.js 14.2.35, React 18, build production rồi `npm run start`, cổng 3000 |
| Bộ phát tải | Node.js v24.15.0, chạy cùng máy với ứng dụng |
| PostgreSQL dùng bởi backend | `localhost:5432`, database `hotel_booking`; kết nối TCP thực tế tới tiến trình `postgres` trên Windows (PID 9308 tại lúc kiểm tra) |
| Docker | Có hotel-postgres, hotel-redis; có cả PostgreSQL và ClickHouse của dự án khác |
| Dữ liệu trả về | 8 khách sạn; 18 kết quả tìm phòng trong preflight |
| Ngày tìm phòng | Check-in 10/11/2026, check-out 12/11/2026; 2 khách, 1 phòng |

**Không coi số đo này là benchmark PostgreSQL trong Docker.** Dù container hotel-postgres đã bật, socket backend đang kết nối tiến trình PostgreSQL Windows. Phải xác định đúng DB trước khi backup, migration hoặc chuyển dữ liệu lên server.

ClickHouse của dự án khác có dùng CPU trong lúc đo (các mẫu quan sát khoảng 13–84% theo Docker stats). Không dừng dịch vụ khác. Các ứng dụng cùng chia sẻ CPU/RAM; chưa có chuỗi CPU/GC/DB metrics đầy đủ để xác định chính xác nút thắt.

## 3. Phương pháp

Script: [performance-test.mjs](performance-test.mjs), dùng HTTP keep-alive, tải dạng closed-loop: mỗi worker gửi request tiếp theo sau khi request trước hoàn tất; không có think time.

- Trực tiếp backend: `/api/availability/search?...` và `/api/hotels`.
- Qua Next.js: `/api/backend/availability/search?...` và `/api/backend/hotels`.
- Tỷ lệ 80% search / 20% hotels; dùng cùng tham số search trong toàn bộ lượt đo.
- Preflight phải trả HTTP 200 và JSON array không rỗng. Mọi request trong stage đều kiểm tra cùng điều kiện này; chưa kiểm chứng từng trường dữ liệu nghiệp vụ.
- Warm-up search 10 giây; các stage 1, 5, 10, 20, 40, 80 chạy 20 giây/stage, nghỉ 2 giây giữa stage.
- Đo bổ sung qua frontend ở concurrency 100 trong 60 giây, có warm-up riêng. Đây là lượt đo sau, không chạy đồng thời với lượt backend.
- Timeout mỗi request 5 giây. Latency tính từ lúc gửi tới khi đọc hết body và parse JSON. RPS dùng thời gian thực tế, bao gồm chờ request cuối hoàn tất.
- Ngưỡng tạm dùng: **p95 < 1.000 ms và tỷ lệ lỗi < 1%**. Script dừng tăng tải sau stage đầu không đạt. Đây là ngưỡng phục vụ thử nghiệm, chưa phải SLO đã thống nhất cho sản phẩm.
- Chỉ GET vào localhost; script không tạo booking, gửi email hoặc gọi thanh toán.

## 4. Kết quả backend trực tiếp

Lượt đo 09:37:25–09:39:47, UTC+7; 38.931 request.

| Request đồng thời | Request/giây | p50 (ms) | p95 (ms) | p99 (ms) | Lỗi |
|---:|---:|---:|---:|---:|---:|
| 1 | 70,48 | 14,68 | 24,16 | 30,36 | 0 |
| 5 | 327,96 | 16,54 | 22,83 | 29,23 | 0 |
| 10 | 389,60 | 24,87 | 43,17 | 59,65 | 0 |
| 20 | 383,62 | 49,95 | 85,10 | 110,93 | 0 |
| 40 | 395,23 | 97,09 | 157,55 | 204,07 | 0 |
| 80 | 374,02 | 208,50 | 316,43 | 394,70 | 0 |

Tất cả đạt ngưỡng tạm. Ở mức 80, p95 riêng search = 320,70 ms; hotels = 292,31 ms.

Dữ liệu gốc: [performance-results.json](performance-results.json).

## 5. Kết quả qua frontend production

Lượt tăng dần: 09:39:57–09:42:20, UTC+7; 24.217 request.

Lượt 100 bổ sung: 10:07:23–10:08:35, UTC+7; 12.620 request trong stage 60 giây. Khoảng thời gian này bao gồm warm-up và nghỉ cuối; lượt đo cách lượt trước nên điều kiện tải nền có thể thay đổi.

| Request đồng thời | Thời gian stage | Request/giây | p50 (ms) | p95 (ms) | p99 (ms) | Lỗi |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 20 giây | 49,68 | 20,11 | 34,50 | 39,46 | 0 |
| 5 | 20 giây | 200,86 | 24,40 | 41,50 | 57,83 | 0 |
| 10 | 20 giây | 226,62 | 42,07 | 68,14 | 89,46 | 0 |
| 20 | 20 giây | 243,31 | 76,70 | 121,93 | 151,50 | 0 |
| 40 | 20 giây | 247,53 | 152,92 | 218,77 | 289,75 | 0 |
| 80 | 20 giây | 237,71 | 318,81 | 454,84 | 680,16 | 0 |
| 100 | 60 giây | 209,43 | 455,35 | 665,65 | 781,96 | 0 |

Tất cả đạt ngưỡng tạm. Ở mức 100, p95 riêng search = 669,24 ms; hotels = 653,28 ms; request chậm nhất = 1.126,76 ms. p95 đạt không có nghĩa mọi request đều dưới 1 giây.

Dữ liệu gốc: [performance-proxy-results.json](performance-proxy-results.json), [performance-proxy-100-results.json](performance-proxy-100-results.json).

Sau khi ngừng tải, `/actuator/health`, `/api/hotels` và `/api/backend/hotels` đều trả HTTP 200. Đây là smoke test khả năng đáp ứng, không phải chứng minh phục hồi sau sự cố vì chưa gây sự cố.

## 6. Hiểu kết quả và hướng tối ưu

**p95 = 665,65 ms** nghĩa là ít nhất 95% request quan sát trong stage hoàn tất trong khoảng thời gian đó. RPS là tổng request của cả hai endpoint, không phải RPS riêng từng endpoint.

Qua proxy đạt throughput thấp hơn backend trực tiếp trong các lượt đo. Chênh lệch bao gồm Next.js, HTTP hop bổ sung và khác biệt tài nguyên tại thời điểm đo; chưa đủ bằng chứng để quy toàn bộ cho frontend.

Đọc code `AvailabilityService.search()` cho thấy khi không chọn hotel, hệ thống lấy danh sách room type rồi `evaluate()` gọi repository lấy availability cho từng loại phòng. Số lượt truy vấn có thể tăng theo số loại phòng. Đây là ứng viên tối ưu khi dữ liệu lớn: đo query count/slow query, xem execution plan rồi cân nhắc truy vấn tổng hợp/batch và lọc tại DB. **Chưa chứng minh đây là nguyên nhân của plateau hiện tại.**

Không tăng Hikari pool, thread count hay thêm Redis cache chỉ dựa vào các con số trên. Cache tồn phòng cần thiết kế độ cũ dữ liệu; thao tác giữ phòng vẫn phải kiểm tra tồn và bảo vệ đồng thời tại nơi ghi dữ liệu.

## 7. Chạy lại trên máy này

Yêu cầu Node.js, backend tại 8080 và frontend production tại 3000. Kiểm tra đúng DB trước khi chạy; ngày tìm phòng phải còn hợp lệ và có dữ liệu. Script hiện cố định ngày 10–12/11/2026: sửa hai ngày trong `paths` khi cần.

Terminal backend tại thư mục gốc:

```powershell
mvn spring-boot:run
```

Terminal frontend riêng:

```powershell
cd D:\hotel-booking\hotel-booking-frontend
npm run build
npm run start
```

Terminal phát tải tại `D:\hotel-booking`, chờ build xong trước khi đo:

```powershell
$env:LOAD_BASE='http://127.0.0.1:8080'
$env:LOAD_PREFIX='/api'
$env:LOAD_LEVELS='1,5,10,20,40,80'
$env:LOAD_SECONDS='20'
$env:LOAD_OUTPUT='performance-backend-rerun.json'
node performance-test.mjs
```

Sau khi lượt trên hoàn tất, đo qua Next.js:

```powershell
$env:LOAD_BASE='http://127.0.0.1:3000'
$env:LOAD_PREFIX='/api/backend'
$env:LOAD_OUTPUT='performance-proxy-rerun.json'
node performance-test.mjs
```

Kiểm tra mức 100 riêng:

```powershell
$env:LOAD_LEVELS='100'
$env:LOAD_SECONDS='60'
$env:LOAD_OUTPUT='performance-proxy-100-rerun.json'
node performance-test.mjs
```

Đọc trường `stages[].pass`, `errorRate`, `latencyMs.p95`, `stopReason` trong JSON; không chỉ nhìn exit code. Tên output trùng sẽ ghi đè kết quả cũ. Dùng Ctrl+C để ngừng khi cần; ngắt cưỡng bức có thể chưa lưu báo cáo hoàn chỉnh.

Script giới hạn localhost HTTP, tối đa 100 worker và 60 giây/stage. Không chạy đồng thời hai bộ phát tải nếu muốn so sánh từng đường đi độc lập.

## 8. Để xác định công suất production

1. Dựng staging tương đương production, dữ liệu đủ lớn và đa dạng ngày/hotel. Dùng máy phát tải riêng qua HTTPS, không dùng số đo laptop để cam kết VPS.
2. Thống nhất SLO theo từng nghiệp vụ, ví dụ search p95 < 1 giây và lỗi kỹ thuật < 1%; booking cần thêm tiêu chí không oversell, không mất/nhân đôi giao dịch.
3. Dùng công cụ phát tải có arrival rate cố định để thử mức quanh 100/150/200/250 RPS trước; theo dõi tải thực nhận, backlog và dropped iterations. Các mức là điểm bắt đầu thử, không phải năng lực đã xác nhận.
4. Lặp từng mức nhiều lần; giữ 10–15 phút/mức, sau đó soak 30–60 phút hoặc dài hơn ở mức dự kiến vận hành. Theo dõi CPU/RAM/GC, DB pool pending, query/lock wait, Redis và hàng đợi tác vụ.
5. Thử luồng search -> hold -> payment callback trên database riêng, tài khoản/dữ liệu thử và dịch vụ email/payment sandbox hoặc stub; kiểm tra cả tranh phòng cuối, callback lặp, hết hạn hold và hoàn kho.
6. Đo trình duyệt riêng cho tải trang, JavaScript, ảnh và Core Web Vitals. API proxy benchmark không đo các phần đó.
7. Chọn ngưỡng vận hành thấp hơn mức đã đạt bền vững, có khoảng dự phòng theo mức biến động thực tế. Thử overload và recovery có kiểm soát trên staging.

Closed-loop hiện tại tự gửi chậm lại khi server chậm; vì vậy có thể đánh giá nhẹ mức độ hàng chờ so với traffic thực đến liên tục. Chưa có soak, cold-cache, dataset lớn hay thử ghi dữ liệu: **giới hạn tối đa toàn hệ thống vẫn chưa được xác định**.

Hướng dẫn tiếp theo: [SAFE_DEPLOYMENT.md](SAFE_DEPLOYMENT.md).
