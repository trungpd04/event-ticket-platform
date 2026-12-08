# Phase 02 — Event Management và Discovery

## Mục tiêu

Bao phủ vòng đời event từ lúc organizer tạo, admin duyệt, công khai để khách tìm kiếm, đến khi event bắt đầu và kết thúc.

## Dữ liệu và chức năng đã có

- Event, settings, thông tin ngân hàng nhận payout và ảnh thumbnail/banner.
- Category; province/ward; option set cho dữ liệu cấu hình.
- Ticket type được nhập trong wizard tạo event và thuộc domain ticketing.
- Fee policy mặc định, gán policy bởi admin và snapshot phí trên event.
- Promotion code và kiểm tra mã giảm giá.
- Favorite event của customer.
- Dashboard admin, danh sách/chi tiết event cho admin và organizer.
- Event update request cho event đã publish/ongoing.
- Scheduler tự chuyển trạng thái theo thời gian và nhắc event chờ duyệt.

## Vòng đời event

| Trạng thái | Ý nghĩa |
|---|---|
| `PENDING` | Bản nháp hoặc dữ liệu chưa gửi duyệt |
| `PENDING_REVIEW` | Đang chờ admin duyệt |
| `PUBLISHED` | Đã duyệt, công khai và có thể bán vé |
| `ONGOING` | Event đang diễn ra |
| `CLOSED` | Event đã kết thúc/đóng |

Organizer tạo event và gửi duyệt. Admin publish event sau khi kiểm tra. Scheduler chuyển `PUBLISHED -> ONGOING -> CLOSED` theo thời gian. Event đã public không được cập nhật trực tiếp các trường nhạy cảm; organizer gửi `EventUpdateRequest`, admin approve/reject và hệ thống lưu người xử lý/lý do.

## API chính

### Public/customer

- `GET /api/v1/events` và `GET /api/v1/events/{id}`.
- `GET /api/v1/categories`.
- `GET /api/v1/provinces` và `GET /api/v1/provinces/{code}/wards`.
- `POST/DELETE /api/v1/events/{id}/favorites` và `GET /api/v1/users/me/favorites`.
- `POST /api/v1/promotions/validate`.

Danh sách public do backend cố định status public, kết hợp keyword, category, location, time/price và pagination; client không được dùng endpoint public để đọc event nội bộ.

### Organizer

- `POST /api/v1/events` tạo event.
- `PUT /api/v1/events/{id}` cập nhật event khi được phép.
- `POST /api/v1/events/{id}/request-publish` gửi duyệt.
- `POST /api/v1/events/{id}/update-requests` yêu cầu sửa event đã public.
- `GET /api/v1/events/{id}/organizer` và `/api/v1/events/organizer/events`.
- `GET/POST/DELETE /api/v1/organizer/events/{eventId}/checkers/**` quản lý phân công checker.
- CRUD promotion theo event.

### Admin

- CRUD category, fee policy và option set.
- Danh sách/chi tiết event; publish, close, đổi trạng thái, gán fee policy.
- Danh sách/chi tiết/approve/reject event update request.
- Dashboard statistics.

## Fee policy và snapshot

Fee policy gồm các khoản phần trăm/cố định phục vụ hai phía:

- Phí customer được cộng vào số tiền customer thanh toán.
- Commission organizer được trừ khỏi doanh thu gross khi tính net revenue/payout.
- Khi event được publish, policy được snapshot vào event để thay đổi policy về sau không làm đổi giao dịch lịch sử.
- Chỉ admin chọn/gán policy; organizer chỉ đọc policy mặc định khi lập kế hoạch giá vé.

Order tiếp tục snapshot các con số tài chính để việc đối soát không phụ thuộc cấu hình mới.

## Ảnh và upload

Frontend upload file trước, nhận file ID rồi gửi `thumbnailFileId`/`bannerFileId` trong request event. Backend kiểm tra file tồn tại, quyền sở hữu và trạng thái liên kết trước khi gắn với event. Response trả thông tin ảnh đã liên kết.

## Discovery và UI

Frontend hiện có trang public event, event card/search; organizer có wizard gồm thông tin event, settings, ticket và payout; admin có màn duyệt event, update request, category, option set và fee policy.

## Luồng nghiệp vụ chi tiết và rules

### 1. Tạo event

**Actor:** user có role organizer.

1. Backend đọc organizer từ access token, không nhận organizer ID từ request.
2. Kiểm tra thời gian event, thời gian bán, danh sách ticket type và giới hạn mua.
3. Kiểm tra category đang active, province và ward tồn tại.
4. Lấy fee policy mặc định đang active; nếu không có thì không cho tạo.
5. Tạo event ở `PENDING_REVIEW`, gắn organizer và policy mặc định.
6. Tạo ticket types, settings, payout bank info nếu có.
7. Kiểm tra/link thumbnail và banner đã upload.
8. Trả event đã enrich category/location/images/tickets/settings/payout.

**Rules:** start time phải sau thời điểm hiện tại ít nhất hơn 1 giờ; end phải sau start; sale end phải sau sale start và không sau event start; phải có ít nhất một ticket type; tên ticket type không trùng không phân biệt hoa/thường; `1 <= minPerOrder <= maxPerOrder <= totalQuantity`; thumbnail/banner bắt buộc và đúng owner/type.

### 2. Cập nhật event chưa public

1. Xác minh event thuộc organizer.
2. Chỉ cho sửa khi `PENDING` hoặc `PENDING_REVIEW` và thời gian mở bán chưa tới.
3. Ghép trường request nullable với dữ liệu cũ rồi kiểm tra lại timeline.
4. Kiểm tra category/location mới nếu có.
5. Đồng bộ settings, payout info, ticket types và ảnh.
6. Đặt event về `PENDING_REVIEW` sau thay đổi.

**Rules ticket type khi update:** ID phải thuộc event; tên vẫn duy nhất; tổng quantity mới không được nhỏ hơn số đã bán/materialize theo ledger hiện tại; type bị bỏ khỏi request sẽ bị xoá; danh sách gửi lên không được rỗng.

### 3. Gửi duyệt và publish

- Organizer gọi request-publish: phải là owner, event còn editable và có ticket type với quantity > 0; trạng thái thành `PENDING_REVIEW`.
- Admin có thể đổi fee policy khi event đang `PENDING_REVIEW`; policy phải active.
- Khi publish: backend kiểm tra đúng trạng thái, có ticket, warm ticket pool, snapshot ba giá trị phí, sinh event secret key nếu chưa có rồi chuyển `PUBLISHED`.

**Rules:** chỉ `PENDING_REVIEW -> PUBLISHED`; không publish với policy inactive/missing; snapshot phí không tự đổi khi policy gốc đổi; secret của event không trả cho client.

### 4. Scheduler và đóng event

1. Scheduler tìm `PUBLISHED` có `startTime <= now` và chuyển sang `ONGOING`.
2. Scheduler tìm `ONGOING` có `endTime <= now` và chuyển sang `CLOSED`.
3. Admin có thể đóng thủ công event `PUBLISHED` hoặc `ONGOING`.

**Rules:** scheduler start chạy mỗi phút; scheduler end chạy mỗi 5 phút; admin status API chỉ cho `PENDING_REVIEW -> PUBLISHED` và `PUBLISHED -> CLOSED`; không cho ép sang `ONGOING`, quay về `PENDING`, hoặc tự đặt `PENDING_REVIEW`; đóng event gọi hook đóng bán vé.

**Giới hạn hiện tại:** `TicketService.closeTicketSales` mới chỉ ghi log, chưa cập nhật dữ liệu ticket type. Việc ngừng reserve thực tế dựa vào event không còn `PUBLISHED`.

### 4.1. Nhắc admin duyệt event

1. Mỗi ngày lúc 08:00 theo timezone cấu hình, scheduler lấy event `PENDING_REVIEW` có ticket sale start trong tương lai.
2. Tìm các admin `ACTIVE`.
3. Tạo email HTML liệt kê event/thời gian mở bán và escape title trước khi chèn HTML.
4. Gửi email cho từng admin; nếu không có event hoặc admin thì không gửi.

**Rules:** đây là reminder, không tự approve/reject; mail disabled/no-op không làm thay đổi trạng thái event.

### 5. Danh sách và chi tiết public

1. Backend luôn khởi tạo filter `status=PUBLISHED`; tham số status từ client không quyết định visibility.
2. Chỉ lấy event chưa bắt đầu và còn trước ticket sale end.
3. Áp dụng keyword title, khoảng ngày, time filter, category, province, min/max price và pageable.
4. Specification ưu tiên thứ tự public theo rule database rồi enrich response.
5. Chi tiết public chỉ trả event `PUBLISHED` hoặc `ONGOING`, kèm ticket types và promotions đang active.

**Rules:** event draft/review/closed không đọc bằng public detail; ongoing có thể xem chi tiết nhưng không còn nằm trong listing mua vé; organizer/admin dùng endpoint riêng để xem mọi trạng thái.

### 6. Yêu cầu sửa event đã public

1. Organizer chỉ tạo request cho event của mình đang `PUBLISHED` hoặc `ONGOING`.
2. Payload được lưu thành bản yêu cầu `PENDING_REVIEW`, chưa sửa event ngay.
3. Admin xem danh sách/chi tiết; chỉ xử lý request còn pending.
4. Approve kiểm tra event vẫn public/ongoing rồi áp dụng description, category, settings, payout info và ảnh được phép; lưu reviewer/time và status `APPROVED`.
5. Reject yêu cầu lý do tối đa 500 ký tự; lưu reviewer/time và `REJECTED`.

**Rules:** request này không sửa title, location, timeline hoặc ticket types; request đã approve/reject không xử lý lại; category mới phải active; ảnh mới vẫn phải vượt rule file ownership/type.

**Giới hạn hiện tại:** lúc admin approve, `applyPublishedEventUpdate` truyền email admin vào bước kiểm tra ownership của file. Vì vậy ảnh do organizer upload có thể bị từ chối nếu owner file không khớp admin. Đây là điểm implementation cần điều chỉnh nếu muốn organizer gửi ảnh mới trong update request.

### 7. Promotion

1. Organizer tạo promotion trên event thuộc sở hữu.
2. Backend kiểm tra code chưa trùng trong cùng event và `validUntil > validFrom`.
3. Validation public chỉ hợp lệ nếu event `PUBLISHED`, code tồn tại, thời điểm hiện tại trong khoảng hiệu lực và `usedCount < usageLimit`.
4. Khi order áp mã, backend tính discount; used count chỉ tăng lúc payment thành công.

**Rules:** code tối đa 50 ký tự; percent 0–100; max discount >= 0; usage limit >= 1; cùng code có thể tồn tại ở event khác; discount không vượt `maxDiscount` và không vượt tiền vé.

**Giới hạn hiện tại:** API organizer lấy danh sách promotion theo event chỉ kiểm tra role `ORGANIZER`, service chưa kiểm tra event ownership. Organizer biết event ID khác có thể đọc promotion của event đó.

### 8. Favorite

1. Customer thêm favorite sau khi backend xác nhận event tồn tại.
2. Cặp customer-event không được trùng.
3. Xoá yêu cầu favorite đúng owner phải tồn tại.
4. Danh sách favorite phân trang, sắp mới nhất trước và enrich event.

**Rules:** favorite hiện kiểm tra event tồn tại, không bắt buộc event đang published tại thời điểm thêm; user chỉ thao tác favorite của chính mình.

### 9. Category và location

- Public chỉ lấy category active và cache theo locale.
- Admin xem tất cả, tạo/cập nhật category; thay đổi làm clear cache.
- Event create/update chỉ tham chiếu category active; province/ward phải tồn tại.

**Rules:** category name và active flag bắt buộc; API hiện chưa có delete category; location là dữ liệu đọc, không có CRUD public.

### 10. Fee policy

1. Admin tạo/cập nhật policy với commission rate, customer rate, flat fee, active/default.
2. Nếu policy mới được đặt default, backend bỏ default ở policy cũ.
3. Không cho policy default là inactive.
4. Không cho bỏ/deactivate default hiện tại nếu không có active default khác.
5. Event mới lấy active default; admin có thể chọn active policy khác trước publish.

**Rules:** hai rate trong [0,1]; flat fee >= 0; tại một thời điểm chỉ có một default theo service; phải luôn có default active phục vụ tạo event.

### 11. Option set và dashboard

- Public đọc các value `ACTIVE`, sắp theo `sortOrder`.
- Admin CRUD option set/value bằng code; update value phải thuộc đúng set code/value code.
- Các config như reservation minutes, payment polling và payout hold days được service đọc từ option set.
- Dashboard đếm event `PENDING_REVIEW`, tổng category và tổng fee policy.

**Rules:** code/name/status bắt buộc; sort order bắt buộc; option set không tự validate ý nghĩa chuỗi value, service tiêu thụ phải parse và có default/lỗi riêng.

### 12. Gán checker cho event

1. Organizer được lấy từ access token; backend kiểm tra event thuộc chính organizer đó.
2. Checker bắt buộc có role `CHECKER`, status `ACTIVE` và `managedByOrganizerId` trùng organizer của event.
3. Backend từ chối checker của ban tổ chức khác và quan hệ bị gán trùng.
4. Lưu quan hệ event-checker; checker có thể đọc danh sách event được gán.
5. Gỡ checker yêu cầu quyền sở hữu event và quan hệ đang tồn tại; không bắt buộc checker còn thuộc organizer để có thể dọn assignment legacy.

**Rules:** admin không tạo hoặc phân công checker; một checker không được gán trùng cùng event; chỉ checker active trong pool riêng của organizer được assign; quyền scan cần đồng thời tài khoản active và quan hệ event-checker còn tồn tại.

## Chưa triển khai hoặc không nên khẳng định

- Elasticsearch/full-text search chuyên dụng; tìm kiếm hiện dùng database specification.
- Cache phân tán cho danh sách event.
- SEO/SSR đầy đủ vì frontend hiện là Vite SPA.
- Quy trình versioning nhiều bản cho toàn bộ event; hiện chỉ có update request chứa dữ liệu thay đổi.
