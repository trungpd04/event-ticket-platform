# LetTicket Checker Mobile

Ứng dụng Flutter dành cho nhân viên `CHECKER` để xem sự kiện được phân công và
check-in vé bằng mã QR.

## Yêu cầu

- Flutter SDK tương thích Dart `^3.11.0`.
- Android SDK hoặc Xcode tùy nền tảng chạy.
- Backend LetTicket đang hoạt động.

## Cài đặt và kiểm tra

```bash
flutter pub get
flutter analyze
flutter test
```

## Chạy ứng dụng

Mặc định ứng dụng kết nối tới môi trường test:

```bash
flutter run
```

Có thể thay API bằng `--dart-define`:

```bash
# Android emulator gọi backend trên máy phát triển
flutter run --dart-define=API_URL=http://10.0.2.2:8081

# iOS simulator
flutter run --dart-define=API_URL=http://localhost:8081

# Máy thật: thay bằng IP LAN của máy chạy backend
flutter run --dart-define=API_URL=http://192.168.1.10:8081

# Production
flutter build apk --release --dart-define=API_URL=https://letticket.live
```

HTTP cleartext chỉ được bật cho Android debug. Bản release nên luôn dùng HTTPS.

## Xác thực

- Chỉ JWT có role `CHECKER` mới được phép vào ứng dụng.
- Access token và refresh token được lưu bằng secure storage của hệ điều hành.
- Access token được làm mới trước khi hết hạn và request `401` được thử lại đúng
  một lần.
- Nếu refresh thất bại hoặc hết hạn, token được xóa và ứng dụng quay về màn hình
  đăng nhập.
- Backend hiện chưa có endpoint revoke/logout, vì vậy logout trên mobile mới xóa
  credential cục bộ. Nên bổ sung revoke refresh token ở backend trong giai đoạn
  hardening bảo mật.

## Quyền thiết bị

- Android: `INTERNET`, `CAMERA`.
- iOS: `NSCameraUsageDescription` cho chức năng quét QR.
