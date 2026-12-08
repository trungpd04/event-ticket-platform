import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:http/http.dart' as http;

import '../config/app_config.dart';
import 'auth_service.dart';

class ApiException implements Exception {
  const ApiException(this.message, {this.statusCode, this.errorCode});

  final String message;
  final int? statusCode;
  final String? errorCode;

  @override
  String toString() => message;
}

class ApiClient {
  ApiClient({required AuthService authService, http.Client? httpClient})
    : _authService = authService,
      _httpClient = httpClient ?? http.Client();

  final AuthService _authService;
  final http.Client _httpClient;

  Future<Map<String, dynamic>> post({
    required String path,
    required Map<String, dynamic> body,
  }) {
    return _send(method: 'POST', path: path, body: body);
  }

  Future<dynamic> get(String path) async {
    final envelope = await _send(method: 'GET', path: path);
    return envelope['data'];
  }

  Future<Map<String, dynamic>> _send({
    required String method,
    required String path,
    Map<String, dynamic>? body,
    bool retryAfterRefresh = true,
  }) async {
    try {
      final session = await _authService.validSession();
      if (session == null) {
        throw const ApiException(
          'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
          statusCode: 401,
        );
      }

      final uri = Uri.parse('${AppConfig.normalizedApiUrl}$path');
      final headers = {
        'Accept': 'application/json',
        'Accept-Language': 'vi-VN',
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ${session.accessToken}',
      };
      final http.Response response;
      if (method == 'GET') {
        response = await _httpClient
            .get(uri, headers: headers)
            .timeout(const Duration(seconds: 15));
      } else {
        response = await _httpClient
            .post(uri, headers: headers, body: jsonEncode(body))
            .timeout(const Duration(seconds: 15));
      }

      if (response.statusCode == 401 && retryAfterRefresh) {
        final refreshed = await _authService.validSession(forceRefresh: true);
        if (refreshed == null) {
          throw const ApiException(
            'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
            statusCode: 401,
          );
        }
        return _send(
          method: method,
          path: path,
          body: body,
          retryAfterRefresh: false,
        );
      }

      final decoded = _decodeResponse(response.body);
      if (response.statusCode < 200 ||
          response.statusCode >= 300 ||
          decoded['success'] == false) {
        throw ApiException(
          decoded['message']?.toString() ?? 'Không thể thực hiện yêu cầu.',
          statusCode: response.statusCode,
          errorCode: decoded['errorCode']?.toString(),
        );
      }
      return decoded;
    } on AuthException catch (error) {
      throw ApiException(
        error.message,
        statusCode: error.statusCode,
      );
    } on ApiException {
      rethrow;
    } on TimeoutException {
      throw const ApiException('Máy chủ phản hồi quá lâu. Vui lòng thử lại.');
    } on SocketException {
      throw const ApiException('Không thể kết nối đến máy chủ.');
    } on FormatException {
      throw const ApiException('Phản hồi máy chủ không hợp lệ.');
    } on http.ClientException {
      throw const ApiException('Không thể kết nối đến máy chủ.');
    }
  }

  Map<String, dynamic> _decodeResponse(String body) {
    if (body.trim().isEmpty) return <String, dynamic>{};
    final decoded = jsonDecode(body);
    if (decoded is! Map<String, dynamic>) throw const FormatException();
    return decoded;
  }
}
