# Luồng checker do ban tổ chức quản lý

## Mục tiêu và ranh giới trách nhiệm

Checker là nhân sự vận hành của từng ban tổ chức, không phải tài nguyên chung do admin nền tảng quản lý. Mỗi organizer tự tạo tài khoản, khóa/mở và phân công checker cho các event của mình. Admin chỉ quản trị nền tảng, duyệt event và cấu hình chính sách; admin không tham gia luồng checker.

## Mô hình dữ liệu

- User checker có role duy nhất `CHECKER`, status `ACTIVE` hoặc `BANNED`.
- `users.managed_by_organizer_id` lưu organizer quản lý checker.
- Một checker thuộc tối đa một organizer; user không phải checker để trường này `NULL`.
- `event_checkers(event_id, checker_id)` là quan hệ phân công và vẫn chống gán trùng một checker vào cùng event.
- Migration `V45__organizer_owned_checkers.sql` backfill checker cũ khi tất cả event đã gán cùng thuộc một organizer. Checker cũ chưa gán được giữ `NULL`; checker từng phục vụ nhiều organizer được khóa và giữ `NULL` để không tiếp tục check-in, sau đó cần đối soát/tạo lại thủ công.

## API và phân quyền

| Actor | Method | Endpoint | Chức năng |
|---|---|---|---|
| Organizer | `GET` | `/api/v1/organizer/checkers` | Danh sách checker của chính mình |
| Organizer | `POST` | `/api/v1/organizer/checkers` | Tạo checker thuộc pool riêng |
| Organizer | `PUT` | `/api/v1/organizer/checkers/{id}/status` | Khóa/mở checker thuộc pool riêng |
| Organizer | `GET` | `/api/v1/organizer/events/{eventId}/checkers` | Xem phân công của event sở hữu |
| Organizer | `POST` | `/api/v1/organizer/events/{eventId}/checkers` | Phân công checker active của mình |
| Organizer | `DELETE` | `/api/v1/organizer/events/{eventId}/checkers/{checkerId}` | Gỡ phân công |
| Checker | `GET` | `/api/v1/checkers/my-events` | Xem event được phân công |
| Checker | `POST` | `/api/v1/check-in` | Quét và sử dụng vé |

Organizer ID luôn lấy từ `AuthenticationPrincipal`; request không được gửi organizer ID để tránh giả mạo ownership. Cả controller lẫn service kiểm tra role, còn service kiểm tra quyền sở hữu dữ liệu.

## Luồng quản lý checker

1. Organizer mở màn “Nhân viên soát vé” trên web.
2. API danh sách lọc trực tiếp bằng organizer ID, không tải toàn bộ checker rồi lọc phía client.
3. Khi tạo, backend kiểm tra email duy nhất không phân biệt hoa/thường, hash password, gán role `CHECKER`, status `ACTIVE` và owner organizer.
4. Organizer có thể khóa/mở tài khoản của mình. Khóa không xóa assignment để giữ lịch sử và có thể phục hồi.
5. Organizer không thể đọc hoặc cập nhật checker của organizer khác.

## Luồng phân công

1. Từ danh sách event, organizer mở màn phân công; frontend tải song song pool checker và danh sách đã phân công.
2. UI chỉ cho chọn checker `ACTIVE` chưa được gán event.
3. Backend tải event và xác nhận `event.organizerId` trùng principal.
4. Backend xác nhận user có role `CHECKER`, owner trùng organizer và status `ACTIVE`.
5. Backend lưu assignment; unique constraint/service chống gán trùng.
6. Khi gỡ, backend kiểm tra ownership của event trước khi xóa quan hệ. Không bắt buộc checker còn thuộc organizer để các assignment legacy/sai owner vẫn có thể được dọn khỏi event của mình.

Không dựa vào việc ẩn menu/nút trên frontend để bảo vệ dữ liệu. Request chéo organizer bị service từ chối ngay cả khi gọi API trực tiếp.

## Luồng check-in và vô hiệu hóa tài khoản

1. Checker đăng nhập mobile và nhận access/refresh token theo auth flow chung.
2. Mobile tải event được gán qua `/api/v1/checkers/my-events`.
3. Khi quét QR, backend đọc lại user checker từ database trước khi parse QR.
4. Nếu status khác `ACTIVE` hoặc không còn role `CHECKER`, request bị từ chối ngay; access token cũ không giúp tiếp tục check-in.
5. Sau đó backend mới verify QR, event `ONGOING`, assignment và trạng thái vé trước khi chuyển `PAID -> USED` nguyên tử.

## Giao diện web

- Menu checker được gỡ khỏi khu vực admin và thêm vào khu vực organizer.
- `/organizer/checkers` quản lý pool nhân sự riêng.
- `/organizer/events/{eventId}/checkers` là màn phân công/gỡ checker của event.
- Checker bị khóa vẫn có thể xuất hiện trong danh sách đã phân công để organizer nhận biết, nhưng không xuất hiện trong lựa chọn phân công mới và không thể check-in.

## Trường hợp lỗi bắt buộc

- Email đã tồn tại: không tạo checker.
- Event không thuộc organizer: không xem/gán/gỡ assignment.
- Checker không thuộc organizer: không cập nhật status hoặc gán; organizer vẫn được gỡ assignment hiện hữu khỏi event của chính mình.
- Checker bị khóa: không gán mới và không check-in.
- Checker chưa được gán hoặc event không `ONGOING`: không check-in.
- Assignment đã tồn tại: không tạo bản ghi trùng.

## Kiểm thử hồi quy tối thiểu

- Organizer A không thấy/sửa/assign checker của organizer B.
- Organizer A không quản lý assignment trên event của organizer B.
- Chỉ checker active được assign; checker vừa bị khóa bị chặn với token đã phát.
- Gỡ assignment làm checker mất quyền scan event.
- Hai request check-in đồng thời chỉ có một request chuyển vé sang `USED` thành công.
- Mobile vẫn đọc được danh sách event đã gán; contract endpoint checker không thay đổi.
