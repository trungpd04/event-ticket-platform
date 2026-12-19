# Selenium E2E tests

Bộ test giao diện độc lập cho Event Ticket Platform, sử dụng Selenium WebDriver và JUnit 5.

## Điều kiện chạy

- Java 11 trở lên (khuyến nghị Java 21).
- Maven 3.6 trở lên.
- Google Chrome hoặc Chromium.
- Frontend và backend đang chạy, hoặc dùng môi trường test đã deploy.

Selenium Manager tự tải/chọn ChromeDriver phù hợp khi chạy lần đầu.

## Chạy local

Khởi động PostgreSQL và backend:

```bash
docker compose -f backend/docker-compose.yml up -d postgres-test
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=test
```

Khởi động frontend trong terminal khác:

```bash
cd frontend
yarn start
```

Chạy Selenium từ thư mục `e2e-tests` (wrapper này dùng chung Maven Wrapper 3.9.x của backend):

```bash
./mvnw test
```

Mặc định test sử dụng:

- URL: `http://localhost:3000`
- Admin: `admin@example.com`
- Password: `Admin@123`
- Headless: `true`

Có thể ghi đè bằng biến môi trường:

```bash
E2E_BASE_URL=https://test.letticket.live \
E2E_ADMIN_EMAIL=admin@example.com \
E2E_ADMIN_PASSWORD='your-password' \
E2E_ORGANIZER_EMAIL=organizer@example.com \
E2E_ORGANIZER_PASSWORD='your-password' \
E2E_CUSTOMER_EMAIL=customer@example.com \
E2E_CUSTOMER_PASSWORD='your-password' \
E2E_EVENT_ID=1 \
E2E_ORDER_ID=1 \
E2E_UPDATE_REQUEST_ID=1 \
E2E_HEADLESS=true \
./mvnw test
```

Hoặc dùng Java system properties:

```bash
./mvnw test \
  -De2e.base-url=http://localhost:3000 \
  -De2e.admin-email=admin@example.com \
  -De2e.admin-password='Admin@123' \
  -De2e.headless=false
```

Khi test thất bại, screenshot, URL và HTML hiện tại được lưu tại:

```text
e2e-tests/target/selenium-artifacts/
```

## Cấu trúc

```text
src/test/java/com/trungpd/eventticket/e2e/
├── config/  # WebDriver, cấu hình và failure artifacts
├── pages/   # Page Object Model
└── tests/   # Test cases
```

Các test hiện tại bao gồm:

- Validation khi bỏ trống form đăng nhập.
- Hiển thị lỗi khi sai thông tin đăng nhập.
- Đăng nhập admin thành công và lưu access token.
- Toàn bộ route công khai và các màn hình auth.
- Toàn bộ route tĩnh của Admin và Organizer.
- Danh sách đơn hàng và hành vi checkout thiếu reservation của Customer.
- Route động: event detail, edit event, gán checker, order detail, duyệt event và duyệt update request.
- Route guard cho anonymous và trường hợp truy cập sai vai trò.
- Validation form đăng ký và quên mật khẩu.

Các test cần dữ liệu/người dùng theo vai trò sẽ được skip có chủ đích nếu biến môi trường tương ứng chưa được cấu hình. Trên GitHub, thêm các repository secrets:

- `E2E_ORGANIZER_EMAIL`, `E2E_ORGANIZER_PASSWORD`
- `E2E_CUSTOMER_EMAIL`, `E2E_CUSTOMER_PASSWORD`

Và repository variables trỏ đến dữ liệu fixture ổn định:

- `E2E_EVENT_ID`
- `E2E_ORDER_ID`
- `E2E_UPDATE_REQUEST_ID`

