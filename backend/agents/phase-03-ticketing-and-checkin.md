# Phase 03 — Ticketing, Reservation và Check-in

## Mục tiêu

Quản lý loại vé, cấp phát pool vé an toàn khi nhiều người mua đồng thời, phát QR có chữ ký và check-in một lần.

## Ticket type và trạng thái vé

Ticket type thuộc một event, chứa giá, số lượng, giới hạn mua và khoảng thời gian bán. Vé vật lý trong pool có các trạng thái:

| Trạng thái | Ý nghĩa |
|---|---|
| `AVAILABLE` | Có thể giữ chỗ |
| `RESERVED` | Đang thuộc reservation/order chờ thanh toán |
| `PAID` | Đã thanh toán, có thể dùng để vào event |
| `USED` | Đã check-in |

## Ticket pool đã triển khai

- Khi publish event, hệ thống warm một batch vé ban đầu.
- Khi reserve thiếu row `AVAILABLE`, `TicketService` tự inline refill theo batch thay vì yêu cầu tạo toàn bộ vé trước.
- Ledger `availableQuantity` trên ticket type giảm khi tạo thêm row vật lý, không giảm lần nữa lúc reserve.
- Reserve dùng query có khoá hàng/`SKIP LOCKED` để hạn chế bán trùng khi có request đồng thời.
- Vé reservation hết hạn có thể được reclaim/release về `AVAILABLE`.
- Order detail giữ liên kết với các ticket đã reserve.

API:

- `POST /api/v1/events/{eventId}/ticket-types`.
- `GET /api/v1/events/{eventId}/ticket-types` và `/organizer`.
- `POST /api/v1/tickets/reserve`.
- `POST /api/v1/tickets/release`.
- `GET /api/v1/tickets/{id}/status`.

## QR vé có chữ ký

- Mỗi event có secret riêng.
- `TicketQrService` tạo/verify payload QR ký số, chứa định danh vé/event và dữ liệu kiểm tra cần thiết.
- Order trả danh sách vé/QR cho đúng customer qua `GET /api/v1/orders/{id}/tickets`.
- Có logic backfill QR cho vé cũ chưa có mã.
- Không tin ticket ID dạng text từ client nếu chữ ký không hợp lệ.

## Checker và check-in

1. Organizer tạo tài khoản checker trong pool riêng và gán checker vào event thuộc sở hữu.
2. Checker xem event được phân công qua `GET /api/v1/checkers/my-events`.
3. Checker scan QR và gọi `POST /api/v1/check-in`.
4. Backend verify chữ ký, event, quyền checker, trạng thái event `ONGOING`, trạng thái vé `PAID` và ownership liên quan.
5. Check-in hợp lệ chuyển vé sang `USED`; request lặp bị từ chối.

## Tính nhất quán

- Reserve/refill/release chạy trong transaction.
- Update trạng thái có điều kiện để tránh hai checker cùng dùng một vé.
- Order paid mới chuyển vé từ `RESERVED` sang `PAID`.
- Order cancel/expire chỉ trả các vé vẫn còn `RESERVED`.

## Luồng nghiệp vụ chi tiết và rules

### 1. Tạo và xem ticket type

1. Organizer tạo type cho event thuộc sở hữu.
2. Backend hiện endpoint riêng chỉ cho tạo khi event `PENDING`.
3. Kiểm tra tên không trùng trong event, price/quantity và giới hạn mỗi order.
4. `availableQuantity` ban đầu bằng `totalQuantity` và biểu diễn phần chưa materialize thành row ticket.

**Rules:** price >= 0; total >= 1; min/max >= 1; `min <= max <= total`; public chỉ xem ticket types khi event `PUBLISHED`; organizer owner xem được ở mọi trạng thái qua endpoint riêng. Wizard tạo event dùng luồng tạo type tích hợp và tạo event ở `PENDING_REVIEW`.

### 2. Warm ticket pool lúc publish

1. Với từng ticket type, lấy `warm = min(totalQuantity, poolWarmSize)`.
2. Insert batch ticket `AVAILABLE` bằng JDBC batch.
3. Giảm ledger `availableQuantity` đúng số đã materialize.

**Rules:** type quantity <= 0 bị bỏ qua; warm size mặc định 100; thao tác nằm trong transaction publish; không gọi warm lại tùy ý vì có thể materialize thêm pool.

### 3. Reserve ticket

**Actor/tiền điều kiện:** customer đã đăng nhập; event `PUBLISHED`; thời gian hiện tại nằm trong cửa sổ bán.

1. Backend lấy thời hạn giữ từ option `RESERVATION_CONFIG/RESERVATION_MINUTES`; không tin `reservationMinutes` client gửi.
2. Tạo order `PENDING_PAYMENT`, code `RES-...`, `expiredAt=now+minutes`.
3. Với từng item, kiểm tra ticket type thuộc event và quantity trong min/max.
4. Tạo order details snapshot unit price/subtotal.
5. Query reserve các row takeable bằng lock/skip locked và gắn order detail/reservedUntil.
6. Nếu thiếu, lock ticket type, đếm row takeable, materialize thêm batch khi thật sự thiếu rồi reserve phần còn lại.
7. Nếu vẫn không đủ, rollback toàn bộ transaction.
8. Cập nhật tổng tiền vé/final tạm thời và trả reservation ID, expiry, ticket IDs.

**Rules:** event ongoing bị báo đã bắt đầu; event khác published bị từ chối; sale chưa mở/đã đóng bị từ chối; config minutes phải active và là số nguyên >= 1; ticket type không được thuộc event khác; không bán thiếu quantity requested; batch refill mặc định tối đa 500 mỗi lần.

### 4. Inline refill và chống oversell

- Khoá pessimistic ticket type trước khi materialize.
- `availableQuantity` là ledger row chưa tạo, còn `AVAILABLE/RESERVED` là trạng thái row đã tạo.
- Chỉ refill khi `quantity - alreadyReserved - takeable > 0`.
- Insert batch rồi giảm ledger bằng update có điều kiện; giảm thất bại làm transaction lỗi.
- Reserve query dùng row locking để hai request không lấy cùng ticket.

### 5. Release reservation

1. Tìm order bằng reservation code và kiểm tra customer owner.
2. Chỉ order `PENDING_PAYMENT` được release.
3. Với từng detail, trả ticket `RESERVED` về `AVAILABLE`, xoá order-detail link/reservedUntil.
4. Chuyển order sang `CANCELLED`.

**Rules:** không release order paid/cancelled/expired; request của user khác bị từ chối; thao tác transaction để order và ticket không lệch trạng thái.

### 6. Sinh QR sau thanh toán

1. Event đã publish phải có secret 256-bit.
2. Khi order paid, mỗi ticket được ký HS256 với secret event.
3. Payload chứa version, ticket ID, event ID, ticket type ID, order ID, order detail ID, issued-at, expiry và JTI ngẫu nhiên.
4. Expiry bằng event end time.
5. Vé paid cũ thiếu QR được backfill khi owner/admin/organizer hợp lệ mở danh sách vé.

**Rules:** không sinh được nếu event thiếu secret; secret chỉ dùng server-side; sửa bất kỳ claim nào làm signature invalid; QR hết hạn không check-in được.

Khi backend khởi động, runner còn sinh secret cho event public/ongoing/closed cũ chưa có secret và tạo lại QR JWT cho ticket `PAID` dùng mã legacy nếu tìm được đầy đủ order detail, order và event.

### 7. Check-in

1. Checker gửi chuỗi QR.
2. Backend decode phần payload chỉ để lấy event ID, sau đó tải event và verify chữ ký bằng secret event.
3. Checker phải còn role `CHECKER`, status `ACTIVE`; event phải `ONGOING` và checker phải được gán event.
4. Tải ticket và so khớp ticket/event/type/order-detail với payload.
5. Ticket phải `PAID`, chưa `USED`.
6. Repository thực hiện update có điều kiện `PAID -> USED`; nếu update count 0 coi là đã dùng do scan đồng thời.
7. Trả thông tin event, ticket type và checked-in time.

**Rules:** decode event ID không đồng nghĩa tin payload; quyết định chỉ sau verify signature; checker bị khóa bị từ chối trước khi parse QR dù token cũ còn hạn; checker active nhưng chưa được gán vẫn không được scan; event chưa bắt đầu/đã đóng bị từ chối; một vé chỉ check-in thành công một lần.

### 8. Xem trạng thái ticket

Backend tìm ticket theo ID và trả `status`, `reservedUntil`. Không thay đổi dữ liệu.

**Rule/giới hạn hiện tại:** controller yêu cầu role `CUSTOMER`, nhưng service chưa kiểm tra ticket có thuộc order của customer đang gọi hay không. Vì vậy một customer biết ticket ID có thể đọc trạng thái của ticket khác. Đây là khoảng trống phân quyền cần sửa, không được mô tả như hành vi mong muốn. API này không trả QR; quyền xem QR vẫn được kiểm tra qua order.

## Phần plan anti-fraud chưa triển khai

Project chưa có:

- Bảng audit `checkin_logs` cho mọi lần scan thành công/thất bại.
- Fraud score/flag và màn hình điều tra gian lận.
- QR động/QR xoay vòng theo thời gian.
- Offline check-in và đồng bộ sau.

Do đó mức bảo vệ hiện tại là QR ký số + phân quyền checker theo event + chuyển trạng thái nguyên tử `PAID -> USED`. Không mô tả các hạng mục trên như tính năng đã hoàn thành.
