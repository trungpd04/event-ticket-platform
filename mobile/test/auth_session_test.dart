import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:mobile/core/services/auth_session.dart';

void main() {
  group('AuthSession', () {
    test('accepts an active CHECKER session', () {
      final now = DateTime.now().millisecondsSinceEpoch ~/ 1000;
      final session = AuthSession.fromTokens(
        accessToken: _jwt({
          'roles': ['CHECKER'],
          'exp': now + 900,
        }),
        refreshToken: _jwt({'roles': [], 'exp': now + 604800}),
      );

      expect(session.isChecker, isTrue);
      expect(session.needsAccessTokenRefresh, isFalse);
      expect(session.isRefreshTokenExpired, isFalse);
    });

    test('rejects a non-checker role at the application boundary', () {
      final now = DateTime.now().millisecondsSinceEpoch ~/ 1000;
      final session = AuthSession.fromTokens(
        accessToken: _jwt({
          'roles': ['CUSTOMER'],
          'exp': now + 900,
        }),
        refreshToken: _jwt({'roles': [], 'exp': now + 604800}),
      );

      expect(session.isChecker, isFalse);
    });

    test('marks expired access and refresh tokens', () {
      final now = DateTime.now().millisecondsSinceEpoch ~/ 1000;
      final session = AuthSession.fromTokens(
        accessToken: _jwt({
          'roles': ['CHECKER'],
          'exp': now - 60,
        }),
        refreshToken: _jwt({'roles': [], 'exp': now - 60}),
      );

      expect(session.needsAccessTokenRefresh, isTrue);
      expect(session.isRefreshTokenExpired, isTrue);
    });

    test('rejects malformed tokens', () {
      expect(
        () => AuthSession.fromTokens(
          accessToken: 'not-a-jwt',
          refreshToken: 'not-a-jwt',
        ),
        throwsA(isA<InvalidTokenException>()),
      );
    });

    test('rejects tokens that belong to different users', () {
      final now = DateTime.now().millisecondsSinceEpoch ~/ 1000;
      expect(
        () => AuthSession.fromTokens(
          accessToken: _jwt({
            'sub': '1',
            'roles': ['CHECKER'],
            'exp': now + 900,
          }),
          refreshToken: _jwt({'sub': '2', 'exp': now + 604800}),
        ),
        throwsA(isA<InvalidTokenException>()),
      );
    });
  });
}

String _jwt(Map<String, dynamic> claims) {
  final header = base64Url.encode(utf8.encode(jsonEncode({'alg': 'HS256'})));
  final payload = base64Url.encode(
    utf8.encode(jsonEncode({'sub': '1', ...claims})),
  );
  return '$header.$payload.signature';
}
