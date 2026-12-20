# Event Ticket Process

Spring Boot process chạy độc lập, không phục vụ HTTP và không phụ thuộc artifact của `backend`.
Process dùng Spring Data JPA với entity/repository riêng để có thể trace và debug từng job dễ dàng.
Process kết nối trực tiếp tới cùng PostgreSQL để xử lý:

- hết hạn order và trả vé;
- chuyển trạng thái event;
- dọn refresh token;
- nhắc event chờ duyệt;
- backfill event secret/ticket QR;
- tạo tài khoản admin ban đầu.

Chạy local bằng Java 21:

```bash
mvn spring-boot:run
```

Database schema vẫn do Flyway của `backend` quản lý. Vì vậy phải migrate database trước khi khởi động process.
