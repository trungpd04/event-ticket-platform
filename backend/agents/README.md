# Bộ phase theo tính năng

Tài liệu trong thư mục này được tổng hợp lại theo **tính năng đang có trong source code**, thay vì theo thứ tự các ý tưởng hoặc migration cũ. Mốc đối chiếu: 08/12/2026.

## Danh sách phase

| Phase | Tài liệu | Phạm vi | Trạng thái |
|---|---|---|---|
| 00 | [Nền tảng và triển khai](phase-00-foundation-and-deployment.md) | Kiến trúc, API convention, DB, storage, Docker/Swarm | Đã có |
| 01 | [Identity và authentication](phase-01-identity-and-authentication.md) | Tài khoản, JWT, refresh cookie, CSRF, Google, OTP | Đã có |
| 02 | [Event management và discovery](phase-02-event-management-and-discovery.md) | Event, category, location, fee, promotion, favorite, admin review | Đã có |
| 03 | [Ticketing và check-in](phase-03-ticketing-and-checkin.md) | Ticket type, pool, reservation, QR ký số, checker | Đã có |
| 04 | [Order và payment](phase-04-orders-and-payments.md) | Order, hết hạn, fee snapshot, Mock/SePay, webhook | Đã có |
| 05 | [Payout và reconciliation](phase-05-payout-and-reconciliation.md) | Yêu cầu chi trả, duyệt, chuyển khoản thủ công, đối soát | Đã có |

Đặc tả xuyên phase cho checker: [Luồng checker do ban tổ chức quản lý](checker-organizer-flow.md).

## Quy ước trạng thái

- **Đã có**: tìm thấy controller/service/entity hoặc UI tương ứng trong project.
- **Một phần**: đã có luồng chính nhưng còn phần được mô tả trong plan cũ chưa có code.
- **Chưa triển khai**: chỉ từng xuất hiện trong plan; không được mô tả như tính năng hiện tại.

## Cách đọc đặc tả

Trong mỗi phase, từng chức năng được trình bày theo bốn phần:

1. **Actor/tiền điều kiện**: ai được thực hiện và dữ liệu phải tồn tại trước đó.
2. **Luồng nghiệp vụ**: thứ tự xử lý thực tế trong controller/service.
3. **Rules**: validation, quyền, trạng thái và công thức mà backend đang áp dụng.
4. **Kết quả/nhánh lỗi**: dữ liệu bị thay đổi và trường hợp bị từ chối.

Các rule trong tài liệu là rule tìm thấy trong code hiện tại, không phải toàn bộ ý tưởng từng được ghi trong các plan cũ.

Các mục **Rule/giới hạn hiện tại** ghi lại hành vi hoặc khoảng trống thực tế của implementation. Chúng không được hiểu là rule nghiệp vụ mong muốn và nên trở thành đầu vào cho backlog sửa lỗi.

## Những nội dung plan cũ không được tính là tính năng hiện tại

- Anti-fraud nâng cao: chưa có bảng `checkin_logs`, fraud flag, API lịch sử check-in hoặc QR xoay vòng. Hệ thống hiện chỉ dùng QR có chữ ký và trạng thái vé `USED` để ngăn check-in lại.
- Payout tự động qua API ngân hàng: hiện admin ghi nhận giao dịch và chứng từ thủ công; chưa có banking provider/webhook payout tự động.
- Hoàn tiền/chargeback đầy đủ: mới có adjustment `REFUND` khi duyệt payout, chưa có workflow refund tiền cho customer.
- Các payment provider `VNPAY`, `MOMO`, `ZALOPAY`, `STRIPE`: enum đã chừa sẵn nhưng chưa có provider implementation. Provider đang dùng là `MOCK` và `SEPAY`.
- Mobile app chưa kết nối backend.

## Nguồn sự thật

Khi tài liệu và code khác nhau, ưu tiên theo thứ tự:

1. Entity, service, controller và security config trong `src/main/java`.
2. Migration trong `src/main/resources/db/migration`.
3. API/types/pages trong `frontend/src`.
4. Các tài liệu phase này.

Không dùng lại số migration hoặc tên file migration được ghi trong các plan cũ; các số đó thuộc lịch sử thiết kế trước khi migration được gom theo domain.
