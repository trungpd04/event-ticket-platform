import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:mobile/core/services/auth_service.dart';
import 'package:mobile/core/services/token_storage.dart';

void main() {
  group('AuthService', () {
    test('logs in and persists a CHECKER session', () async {
      final tokens = _tokens(roles: ['CHECKER']);
      final storage = MemoryTokenStore();
      final service = AuthService(
        tokenStorage: storage,
        httpClient: MockClient((request) async {
          expect(request.url.path, '/api/v1/auth/login');
          expect(request.headers['X-Token-Transport'], 'body');
          return _response({
            'success': true,
            'data': {
              'accessToken': tokens.accessToken,
              'refreshToken': tokens.refreshToken,
            },
          });
        }),
      );

      final session = await service.login(
        email: 'checker@letticket.live',
        password: 'password',
      );

      expect(session.isChecker, isTrue);
      expect(service.isAuthenticated, isTrue);
      expect(storage.tokens?.accessToken, tokens.accessToken);
    });

    test('does not persist a non-CHECKER session', () async {
      final tokens = _tokens(roles: ['CUSTOMER']);
      final storage = MemoryTokenStore();
      final service = AuthService(
        tokenStorage: storage,
        httpClient: MockClient(
          (_) async => _response({
            'success': true,
            'data': {
              'accessToken': tokens.accessToken,
              'refreshToken': tokens.refreshToken,
            },
          }),
        ),
      );

      await expectLater(
        service.login(email: 'customer@example.com', password: 'password'),
        throwsA(
          isA<AuthException>().having(
            (error) => error.message,
            'message',
            contains('CHECKER'),
          ),
        ),
      );
      expect(storage.tokens, isNull);
      expect(service.isAuthenticated, isFalse);
    });

    test(
      'refreshes an expired access token while restoring a session',
      () async {
        final expired = _tokens(roles: ['CHECKER'], accessExpiresIn: -60);
        final refreshed = _tokens(roles: ['CHECKER']);
        final now = DateTime.now().millisecondsSinceEpoch ~/ 1000;
        final rotatedRefreshToken = _jwt({
          'roles': <String>[],
          'exp': now + 604800,
          'jti': 'rotated-refresh-token',
        });
        final storage = MemoryTokenStore()..tokens = expired;
        final service = AuthService(
          tokenStorage: storage,
          httpClient: MockClient((request) async {
            expect(request.url.path, '/api/v1/auth/refresh');
            expect(request.headers['X-Token-Transport'], 'body');
            return _response({
              'success': true,
              'data': {
                'accessToken': refreshed.accessToken,
                'refreshToken': rotatedRefreshToken,
              },
            });
          }),
        );

        expect(await service.restoreSession(), isTrue);
        expect(service.session?.accessToken, refreshed.accessToken);
        expect(storage.tokens?.refreshToken, rotatedRefreshToken);
      },
    );

    test('clears local credentials when refresh fails', () async {
      final expired = _tokens(roles: ['CHECKER'], accessExpiresIn: -60);
      final storage = MemoryTokenStore()..tokens = expired;
      final service = AuthService(
        tokenStorage: storage,
        httpClient: MockClient(
          (_) async => _response({
            'success': false,
            'message': 'Invalid token',
          }, statusCode: 401),
        ),
      );

      expect(await service.restoreSession(), isFalse);
      expect(storage.tokens, isNull);
      expect(service.isAuthenticated, isFalse);
    });

    test(
      'keeps a valid refresh token after a temporary server error',
      () async {
        final expired = _tokens(roles: ['CHECKER'], accessExpiresIn: -60);
        final storage = MemoryTokenStore()..tokens = expired;
        final service = AuthService(
          tokenStorage: storage,
          httpClient: MockClient(
            (_) async => _response({
              'success': false,
              'message': 'Service unavailable',
            }, statusCode: 503),
          ),
        );

        expect(await service.restoreSession(), isTrue);
        expect(storage.tokens?.refreshToken, expired.refreshToken);
        expect(service.isAuthenticated, isTrue);
      },
    );
  });
}

class MemoryTokenStore implements TokenStore {
  TokenPair? tokens;

  @override
  Future<void> clear() async => tokens = null;

  @override
  Future<TokenPair?> read() async => tokens;

  @override
  Future<void> write(TokenPair value) async => tokens = value;
}

TokenPair _tokens({required List<String> roles, int accessExpiresIn = 900}) {
  final now = DateTime.now().millisecondsSinceEpoch ~/ 1000;
  return TokenPair(
    accessToken: _jwt({'roles': roles, 'exp': now + accessExpiresIn}),
    refreshToken: _jwt({'roles': [], 'exp': now + 604800}),
  );
}

String _jwt(Map<String, dynamic> claims) {
  final header = base64Url.encode(utf8.encode(jsonEncode({'alg': 'HS256'})));
  final payload = base64Url.encode(
    utf8.encode(jsonEncode({'sub': '1', ...claims})),
  );
  return '$header.$payload.signature';
}

http.Response _response(Map<String, dynamic> body, {int statusCode = 200}) {
  return http.Response(
    jsonEncode(body),
    statusCode,
    headers: {'content-type': 'application/json'},
  );
}
