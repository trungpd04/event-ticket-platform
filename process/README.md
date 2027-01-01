# Event Ticket Process

Spring Boot process chạy độc lập, không phục vụ HTTP và không phụ thuộc artifact của `backend`.
Process dùng Spring Data JPA với entity/repository riêng để có thể trace và debug từng job dễ dàng.
Process kết nối trực tiếp tới cùng PostgreSQL để xử lý:

- hết hạn order và trả vé;
- chuyển trạng thái event;
- dọn refresh token;
- nhắc event chờ duyệt;
- backfill event secret/ticket QR;
- tạo tài khoản admin ban đầu;
- xử lý bất đồng bộ webhook SePay từ bảng `webhook_inbox` (đánh dấu order PAID, phát hành vé/QR, gửi email vé, tự retry khi lỗi). Cấu hình chu kỳ quét/số retry/batch size nằm trong option set `WEBHOOK_CONFIG` của DB.
- đối soát giao dịch SePay định kỳ bằng API v2 (`SePayReconciliationJob` kéo danh sách giao dịch tiền vào, bơm phần còn thiếu vào `webhook_inbox` để không mất giao dịch khi server sập quá lịch retry của SePay). Bật/tắt qua `RECONCILIATION_ENABLED` và đặt `RECONCILIATION_API_TOKEN` (hoặc env `SEPAY_API_TOKEN`) trong `WEBHOOK_CONFIG`.

Chạy local bằng Java 21:

```bash
mvn spring-boot:run
```

Database schema vẫn do Flyway của `backend` quản lý. Vì vậy phải migrate database trước khi khởi động process.
