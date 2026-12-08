import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;

import '../config/app_config.dart';
import 'auth_session.dart';
import 'token_storage.dart';

enum AuthStatus { initializing, unauthenticated, authenticated }

class AuthException implements Exception {
  const AuthException(this.message, {this.statusCode});

  final String message;
  final int? statusCode;

  bool get isSessionRejected => statusCode == 401 || statusCode == 403;

  @override
  String toString() => message;
}

class AuthService extends ChangeNotifier {
  AuthService({required TokenStore tokenStorage, http.Client? httpClient})
    : _tokenStorage = tokenStorage,
      _httpClient = httpClient ?? http.Client();

  final TokenStore _tokenStorage;
  final http.Client _httpClient;

  AuthSession? _session;
  AuthStatus _status = AuthStatus.initializing;
  Future<AuthSession?>? _refreshOperation;

  AuthSession? get session => _session;
  AuthStatus get status => _status;
  bool get isAuthenticated =>
      _status == AuthStatus.authenticated && _session?.isChecker == true;

  Future<bool> restoreSession() async {
    TokenPair? tokens;
    try {
      tokens = await _tokenStorage.read();
    } catch (_) {
      await _invalidateSession(clearStorage: true);
      return false;
    }

    if (tokens == null) {
      await _invalidateSession(clearStorage: true);
      return false;
    }

    try {
      final restored = AuthSession.fromTokens(
        accessToken: tokens.accessToken,
        refreshToken: tokens.refreshToken,
      );
      if (!restored.isChecker || restored.isRefreshTokenExpired) {
        await _invalidateSession(clearStorage: true);
        return false;
      }

      _session = restored;
      if (restored.needsAccessTokenRefresh) {
        try {
          return await refreshSession() != null;
        } on AuthException catch (error) {
          // Giữ phiên khi thiết bị tạm thời mất mạng hoặc server lỗi. Chỉ
          // refresh 401/403 mới thực sự làm phiên đăng nhập mất hiệu lực.
          if (!error.isSessionRejected && _session != null) {
            _setStatus(AuthStatus.authenticated);
            return true;
          }
          return false;
        }
      }
      _setStatus(AuthStatus.authenticated);
      return true;
    } on InvalidTokenException {
      await _invalidateSession(clearStorage: true);
      return false;
    }
  }

  Future<AuthSession> login({
    required String email,
    required String password,
  }) async {
    final envelope = await _post('/api/v1/auth/login', {
      'email': email.trim().toLowerCase(),
      'password': password,
    });
    final data = envelope['data'];
    if (data is! Map<String, dynamic>) {
      throw const AuthException('Phản hồi đăng nhập không hợp lệ.');
    }

    final accessToken = data['accessToken'];
    final refreshToken = data['refreshToken'];
    if (accessToken is! String || refreshToken is! String) {
      throw const AuthException('Máy chủ không trả về đầy đủ token.');
    }

    final nextSession = AuthSession.fromTokens(
      accessToken: accessToken,
      refreshToken: refreshToken,
    );
    if (!nextSession.isChecker) {
      throw const AuthException('Ứng dụng này chỉ dành cho tài khoản CHECKER.');
    }

    await _saveSession(nextSession);
    return nextSession;
  }

  Future<AuthSession?> validSession({bool forceRefresh = false}) async {
    final current = _session;
    if (current == null || current.isRefreshTokenExpired) {
      await _invalidateSession(clearStorage: true);
      return null;
    }
    if (forceRefresh || current.needsAccessTokenRefresh) {
      return refreshSession();
    }
    return current;
  }

  Future<AuthSession?> refreshSession() async {
    final running = _refreshOperation;
    if (running != null) return running;

    final operation = _performRefresh();
    _refreshOperation = operation;
    try {
      return await operation;
    } finally {
      if (identical(_refreshOperation, operation)) {
        _refreshOperation = null;
      }
    }
  }

  Future<AuthSession?> _performRefresh() async {
    final current = _session;
    if (current == null || current.isRefreshTokenExpired) {
      await _invalidateSession(clearStorage: true);
      return null;
    }

    try {
      final envelope = await _post('/api/v1/auth/refresh', {
        'refreshToken': current.refreshToken,
      });
      final data = envelope['data'];
      final accessToken = data is Map<String, dynamic>
          ? data['accessToken']
          : null;
      if (accessToken is! String) {
        throw const AuthException('Không thể làm mới phiên đăng nhập.');
      }
      final rotatedRefreshToken = data is Map<String, dynamic>
          ? data['refreshToken']
          : null;
      final nextRefreshToken =
          rotatedRefreshToken is String && rotatedRefreshToken.isNotEmpty
          ? rotatedRefreshToken
          : current.refreshToken;

      final nextSession = AuthSession.fromTokens(
        accessToken: accessToken,
        refreshToken: nextRefreshToken,
      );
      if (!nextSession.isChecker) {
        await _invalidateSession(clearStorage: true);
        return null;
      }
      await _saveSession(nextSession);
      return nextSession;
    } on AuthException catch (error) {
      if (error.isSessionRejected) {
        await _invalidateSession(clearStorage: true);
      }
      rethrow;
    } on InvalidTokenException {
      await _invalidateSession(clearStorage: true);
      return null;
    }
  }

  Future<void> logout() async {
    final refreshToken = _session?.refreshToken;
    await _invalidateSession(clearStorage: true);
    if (refreshToken == null) return;

    try {
      await _post('/api/v1/auth/logout', {'refreshToken': refreshToken});
    } catch (_) {
      // Logout cục bộ luôn phải thành công kể cả khi backend cũ chưa có
      // endpoint logout hoặc thiết bị đang mất mạng.
    }
  }

  Future<void> _saveSession(AuthSession session) async {
    try {
      await _tokenStorage.write(
        TokenPair(
          accessToken: session.accessToken,
          refreshToken: session.refreshToken,
        ),
      );
    } catch (_) {
      throw const AuthException('Không thể lưu phiên đăng nhập an toàn.');
    }
    _session = session;
    _setStatus(AuthStatus.authenticated);
  }

  Future<void> _invalidateSession({required bool clearStorage}) async {
    _session = null;
    _setStatus(AuthStatus.unauthenticated);
    if (!clearStorage) return;
    try {
      await _tokenStorage.clear();
    } catch (_) {
      // Trạng thái trong bộ nhớ vẫn phải bị vô hiệu hóa. Lần khởi động tiếp
      // theo sẽ xác thực lại token và thử dọn secure storage một lần nữa.
    }
  }

  void _setStatus(AuthStatus nextStatus) {
    final changed = _status != nextStatus;
    _status = nextStatus;
    if (changed) notifyListeners();
  }

  Future<Map<String, dynamic>> _post(
    String path,
    Map<String, dynamic> body,
  ) async {
    try {
      final response = await _httpClient
          .post(
            Uri.parse('${AppConfig.normalizedApiUrl}$path'),
            headers: const {
              'Content-Type': 'application/json',
              'Accept': 'application/json',
              'Accept-Language': 'vi-VN',
              // Mobile tự lưu refresh token bằng secure storage. Header này
              // yêu cầu backend trả token trong JSON thay vì cookie HttpOnly.
              'X-Token-Transport': 'body',
            },
            body: jsonEncode(body),
          )
          .timeout(const Duration(seconds: 15));
      final decoded = _decodeResponse(response.body);
      if (response.statusCode < 200 ||
          response.statusCode >= 300 ||
          decoded['success'] == false) {
        throw AuthException(
          decoded['message']?.toString() ?? 'Không thể xác thực.',
          statusCode: response.statusCode,
        );
      }
      return decoded;
    } on AuthException {
      rethrow;
    } on TimeoutException {
      throw const AuthException('Máy chủ phản hồi quá lâu. Vui lòng thử lại.');
    } on SocketException {
      throw const AuthException('Không thể kết nối đến máy chủ.');
    } on FormatException {
      throw const AuthException('Phản hồi máy chủ không hợp lệ.');
    } on http.ClientException {
      throw const AuthException('Không thể kết nối đến máy chủ.');
    }
  }

  Map<String, dynamic> _decodeResponse(String body) {
    if (body.trim().isEmpty) return <String, dynamic>{};
    final decoded = jsonDecode(body);
    if (decoded is! Map<String, dynamic>) throw const FormatException();
    return decoded;
  }

  @override
  void dispose() {
    _httpClient.close();
    super.dispose();
  }
}
