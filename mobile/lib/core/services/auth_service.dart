import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;

import '../config/app_config.dart';
import 'auth_session.dart';
import 'token_storage.dart';

class AuthException implements Exception {
  const AuthException(this.message, {this.statusCode});

  final String message;
  final int? statusCode;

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
  Future<AuthSession?>? _refreshOperation;

  AuthSession? get session => _session;
  bool get isAuthenticated => _session?.isChecker == true;

  Future<bool> restoreSession() async {
    try {
      final tokens = await _tokenStorage.read();
      if (tokens == null) return false;

      _session = AuthSession.fromTokens(
        accessToken: tokens.accessToken,
        refreshToken: tokens.refreshToken,
      );
      if (_session?.isChecker != true || _session!.isRefreshTokenExpired) {
        await logout();
        return false;
      }
      if (_session!.needsAccessTokenRefresh) {
        return await refreshSession() != null;
      }
      return true;
    } catch (_) {
      await logout();
      return false;
    }
  }

  Future<AuthSession> login({
    required String email,
    required String password,
  }) async {
    final envelope = await _post('/api/v1/auth/login', {
      'email': email.trim(),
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
      await logout();
      return null;
    }
    if (forceRefresh || current.needsAccessTokenRefresh) {
      return refreshSession();
    }
    return current;
  }

  Future<AuthSession?> refreshSession() {
    final running = _refreshOperation;
    if (running != null) return running;

    final operation = _performRefresh();
    _refreshOperation = operation;
    operation.whenComplete(() {
      if (identical(_refreshOperation, operation)) {
        _refreshOperation = null;
      }
    });
    return operation;
  }

  Future<AuthSession?> _performRefresh() async {
    final current = _session;
    if (current == null || current.isRefreshTokenExpired) {
      await logout();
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

      final nextSession = AuthSession.fromTokens(
        accessToken: accessToken,
        refreshToken: current.refreshToken,
      );
      if (!nextSession.isChecker) {
        await logout();
        return null;
      }
      await _saveSession(nextSession);
      return nextSession;
    } catch (_) {
      await logout();
      return null;
    }
  }

  Future<void> logout() async {
    final hadSession = _session != null;
    _session = null;
    await _tokenStorage.clear();
    if (hadSession) notifyListeners();
  }

  Future<void> _saveSession(AuthSession session) async {
    await _tokenStorage.write(
      TokenPair(
        accessToken: session.accessToken,
        refreshToken: session.refreshToken,
      ),
    );
    _session = session;
    notifyListeners();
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
}
