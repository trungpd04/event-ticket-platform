# Phase 01 — Identity và Authentication

## Mục tiêu

Quản lý tài khoản, phiên đăng nhập, phân quyền và các cách xác thực đã được project triển khai.

## Thành phần đã có

- User và nhiều role: `CUSTOMER`, `ORGANIZER`, `CHECKER`, `ADMIN`.
- Đăng ký, đăng nhập bằng email/password.
- Quên mật khẩu bằng OTP, xác minh OTP và đặt lại mật khẩu.
- Access JWT cho API và refresh JWT có rotation.
- Đăng nhập Google bằng Google ID token.
- Xem/cập nhật hồ sơ người dùng.
- Organizer tạo và khoá/mở các tài khoản checker thuộc đội ngũ riêng.

## API chính

| Method | Endpoint | Chức năng |
|---|---|---|
| `POST` | `/api/v1/auth/register` | Đăng ký |
| `POST` | `/api/v1/auth/login` | Đăng nhập password |
| `POST` | `/api/v1/auth/google` | Xác thực Google ID token |
| `POST` | `/api/v1/auth/refresh` | Rotation refresh token |
| `POST` | `/api/v1/auth/logout` | Thu hồi phiên hiện tại |
| `POST` | `/api/v1/auth/logout-all` | Thu hồi mọi phiên của user |
| `GET` | `/api/v1/auth/csrf` | Lấy CSRF token cho cookie flow |
| `POST` | `/api/v1/auth/forgot-password` | Gửi OTP |
| `POST` | `/api/v1/auth/verify-otp` | Kiểm tra OTP |
| `POST` | `/api/v1/auth/reset-password` | Đặt lại password |
| `GET/PUT` | `/api/v1/users/me` | Hồ sơ hiện tại |
| `GET/POST/PUT` | `/api/v1/organizer/checkers/**` | Organizer quản lý checker riêng |

## Luồng token và cookie

1. Login thường hoặc Google trả access token trong JSON.
2. Mặc định refresh token được gửi bằng cookie `HttpOnly`; JavaScript frontend không đọc trực tiếp được cookie này.
3. Trình duyệt tự gửi refresh cookie khi frontend gọi `/auth/refresh` hoặc `/auth/logout` với credentials.
4. Backend lưu **hash** refresh token cùng family, thời hạn, user-agent/IP và trạng thái thu hồi; backend không lưu cookie trình duyệt.
5. Refresh thành công sẽ thu hồi token cũ, phát token mới và cập nhật cookie. Nếu token cũ bị dùng lại, cả family bị thu hồi.
6. Frontend giữ access token để gắn `Authorization: Bearer ...` cho API; khi access token hết hạn thì gọi refresh.

Backend còn hỗ trợ `X-Token-Transport: body` cho client không dùng cookie. Khi đó refresh token nằm trong body response/request.

## CSRF cho cookie flow

- Filter tạo cookie `XSRF-TOKEN` không `HttpOnly`, để frontend đọc được.
- Với `POST /auth/refresh` và `POST /auth/logout` có refresh cookie, frontend phải gửi cùng giá trị trong header `X-XSRF-TOKEN`.
- Filter so sánh chính xác chuỗi trong cookie và header. Website tấn công có thể khiến browser gửi cookie nhưng không đọc được giá trị CSRF để tạo header hợp lệ do same-origin policy.
- `SameSite`, `Secure`, domain và path lấy từ `app.auth.cookie`; backend không tự suy luận same-site từ request.

## Google Sign-In

1. Frontend hiển thị Google Identity button và nhận `credential` (ID token).
2. Frontend gọi `POST /api/v1/auth/google`.
3. Backend kiểm tra chữ ký, issuer, audience/client-id, thời hạn và email verified.
4. User cũ được tìm theo Google subject/email; user mới được provision rồi phát cặp token như login thường.

Google login dùng popup/token callback tại trang hiện tại; không cần redirect qua một route trung gian như `/sample-page`.

## Security

- Password được hash, không trả trong response.
- JWT filter chỉ xác thực access token và gán `ROLE_{role}` vào SecurityContext.
- Endpoint admin dùng `ROLE_ADMIN`; checker/event organizer được kiểm tra thêm quyền sở hữu hoặc phân công trong service.
- API quản lý checker dùng `ROLE_ORGANIZER`; service luôn lọc theo `managedByOrganizerId` lấy từ access token.
- CORS và cookie credentials phải được cấu hình đồng bộ giữa frontend/backend khi khác origin ở môi trường dev.

## Luồng nghiệp vụ chi tiết và rules

### 1. Đăng ký tài khoản

**Actor/tiền điều kiện:** khách chưa đăng nhập; email hợp lệ, password tối thiểu 8 ký tự, full name không rỗng.

1. Backend kiểm tra email không tồn tại, không phân biệt hoa/thường.
2. Map request sang user, hash password.
3. Gán trạng thái `ACTIVE` và đồng thời hai role `CUSTOMER`, `ORGANIZER`.
4. Lưu user và trả profile không chứa password hash.

**Rules:** email là duy nhất; không nhận role/status từ client; phone không bắt buộc; đăng ký không tự phát token đăng nhập.

### 2. Đăng nhập email/password

1. Tìm user theo email không phân biệt hoa/thường.
2. Nếu không tồn tại hoặc password không khớp, trả cùng lỗi invalid credentials.
3. Từ chối user `BANNED`.
4. Phát access token và một refresh token family mới; lưu SHA-256 hash của refresh token cùng user-agent/IP.
5. Trả access token trong JSON và refresh token qua cookie mặc định.

**Rules:** user Google không có password hash không thể login password; backend không lưu raw refresh token; access token chứa user ID và roles tại thời điểm phát.

**Giới hạn hiện tại:** JWT filter tin status/roles đã snapshot trong access token và không đọc lại user ở mỗi request. Vì vậy user vừa bị `BANNED` hoặc vừa đổi role vẫn có thể dùng access token cũ đến khi token hết hạn; refresh tiếp theo mới kiểm tra banned.

### 3. Đăng nhập Google

1. Frontend nhận Google ID token rồi gửi `/auth/google`.
2. Backend verify chữ ký/JWK, issuer, audience/client ID, expiration và `email_verified`.
3. Tìm user theo Google subject.
4. Nếu chưa có subject nhưng email đã thuộc tài khoản khác, từ chối tự động link để tránh chiếm tài khoản.
5. Nếu chưa có user, provision user Google; race insert được bắt bằng unique constraint và đọc lại bản ghi hợp lệ.
6. Từ chối user `BANNED`, còn lại phát token như login thường.

**Rules:** Google subject là định danh chính; không tự nối tài khoản password chỉ vì trùng email; popup callback chạy tại trang hiện tại, không cần route redirect trung gian.

### 4. Refresh access token

1. Backend ưu tiên refresh token trong cookie; nếu không có mới đọc body.
2. Kiểm tra JWT hợp lệ và đúng loại refresh.
3. Hash raw token để tìm bản ghi database.
4. Kiểm tra token chưa bị thu hồi, chưa hết hạn, family/subject trong JWT khớp database và user không bị ban.
5. Thu hồi token cũ với lý do `ROTATED`.
6. Phát access token và refresh token mới trong cùng family, lưu hash mới.
7. Với cookie transport, cập nhật cookie và xoá refresh token khỏi JSON.

**Rules:** dùng lại token đã revoke sẽ revoke toàn bộ family với `REUSE_DETECTED`; user bị ban làm family bị revoke; refresh cookie phải đi cùng CSRF header trên endpoint này.

### 5. Logout và logout all

- **Logout:** tìm refresh token hiện tại theo hash, nếu còn hiệu lực thì đánh dấu revoke `LOGOUT`, sau đó trả cookie hết hạn. Gọi lặp không gây lỗi nếu token không tồn tại.
- **Logout all:** user phải có access token hợp lệ; backend revoke toàn bộ refresh token của user với `LOGOUT_ALL` rồi xoá cookie hiện tại.

**Rules:** logout không blacklist access token đã phát; access token còn sống đến khi hết hạn. Logout all chỉ chặn các lần refresh tiếp theo.

### 6. Quên và đặt lại mật khẩu

1. `forgot-password` yêu cầu email phải tồn tại.
2. Backend sinh OTP 6 chữ số, loại `FORGOT_PASSWORD`, hạn 5 phút, `used=false`, rồi gửi email.
3. `verify-otp` tìm OTP mới nhất khớp email/code/type; từ chối nếu đã dùng hoặc hết hạn.
4. `reset-password` xác minh lại OTP loại forgot-password, hash password mới rồi đánh dấu OTP đã dùng.

**Rules:** password mới tối thiểu 8 ký tự; OTP chỉ dùng một lần sau reset; gọi verify riêng không đánh dấu OTP used; lỗi gửi mail phụ thuộc cấu hình mail/no-op của môi trường.

**Giới hạn hiện tại:** OTP được sinh bằng `java.util.Random` thay vì `SecureRandom`, chưa có rate limit/attempt limit; forgot-password trả lỗi khi email không tồn tại nên có thể làm lộ việc một email đã đăng ký.

### 7. Hồ sơ người dùng

1. Access token cung cấp user ID.
2. `GET /users/me` trả profile hiện tại.
3. `PUT /users/me` chỉ cập nhật full name và phone qua mapper.

**Rules:** full name bắt buộc; không cho đổi email, role, status hoặc password qua profile API.

### 8. Quản lý checker

1. Organizer xem duy nhất các user `CHECKER` có `managedByOrganizerId` bằng ID của mình.
2. Khi tạo, backend kiểm tra email chưa tồn tại (không phân biệt hoa/thường), hash password, gán duy nhất role `CHECKER`, status `ACTIVE` và organizer quản lý.
3. Organizer chỉ được khóa/mở checker thuộc quyền quản lý của mình; truy cập checker của organizer khác trả not found.
4. Khóa tài khoản không xoá quan hệ phân công để có thể mở lại, nhưng nghiệp vụ check-in đọc lại status và từ chối ngay cả khi access token cũ còn hạn.

**Rules:** chỉ `ORGANIZER` gọi API; organizer ID luôn lấy từ principal, không nhận từ request; password checker tối thiểu 8 ký tự; email duy nhất toàn hệ thống; checker chỉ thuộc một organizer; cập nhật status không dùng API này để biến user thường thành checker.

## Chưa triển khai

- MFA/TOTP.
- Login Apple/Facebook dù giao diện template có thể còn icon.
- Quản lý phiên bằng UI theo từng thiết bị.
- OAuth authorization-code backend redirect; Google hiện dùng ID token từ frontend.
