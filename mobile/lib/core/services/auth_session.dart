import 'dart:convert';

class InvalidTokenException implements Exception {
  const InvalidTokenException(this.message);

  final String message;

  @override
  String toString() => message;
}

class AuthSession {
  AuthSession._({
    required this.accessToken,
    required this.refreshToken,
    required this.userId,
    required this.roles,
    required this.accessTokenExpiresAt,
    required this.refreshTokenExpiresAt,
  });

  final String accessToken;
  final String refreshToken;
  final String userId;
  final Set<String> roles;
  final DateTime accessTokenExpiresAt;
  final DateTime refreshTokenExpiresAt;

  bool get isChecker => roles.contains('CHECKER');

  bool get needsAccessTokenRefresh => accessTokenExpiresAt.isBefore(
    DateTime.now().add(const Duration(seconds: 30)),
  );

  bool get isRefreshTokenExpired => refreshTokenExpiresAt.isBefore(
    DateTime.now().add(const Duration(seconds: 5)),
  );

  factory AuthSession.fromTokens({
    required String accessToken,
    required String refreshToken,
  }) {
    final accessClaims = _decodeClaims(accessToken);
    final refreshClaims = _decodeClaims(refreshToken);
    final accessSubject = _readSubject(accessClaims);
    final refreshSubject = _readSubject(refreshClaims);
    if (accessSubject != refreshSubject) {
      throw const InvalidTokenException(
        'Access token và refresh token không cùng một phiên.',
      );
    }
    final rolesValue = accessClaims['roles'];
    final roles = rolesValue is List
        ? rolesValue.map((role) => role.toString().toUpperCase()).toSet()
        : <String>{};

    return AuthSession._(
      accessToken: accessToken,
      refreshToken: refreshToken,
      userId: accessSubject,
      roles: roles,
      accessTokenExpiresAt: _readExpiry(accessClaims),
      refreshTokenExpiresAt: _readExpiry(refreshClaims),
    );
  }

  static Map<String, dynamic> _decodeClaims(String token) {
    try {
      final parts = token.split('.');
      if (parts.length != 3) throw const FormatException('Invalid JWT');
      final payload = utf8.decode(
        base64Url.decode(base64Url.normalize(parts[1])),
      );
      final decoded = jsonDecode(payload);
      if (decoded is! Map<String, dynamic>) {
        throw const FormatException('Invalid JWT payload');
      }
      return decoded;
    } catch (_) {
      throw const InvalidTokenException('Phiên đăng nhập không hợp lệ.');
    }
  }

  static DateTime _readExpiry(Map<String, dynamic> claims) {
    final expiry = claims['exp'];
    if (expiry is! num) {
      throw const InvalidTokenException('Token không có thời hạn hợp lệ.');
    }
    return DateTime.fromMillisecondsSinceEpoch(expiry.toInt() * 1000);
  }

  static String _readSubject(Map<String, dynamic> claims) {
    final subject = claims['sub']?.toString().trim();
    if (subject == null || subject.isEmpty) {
      throw const InvalidTokenException('Token không có người dùng hợp lệ.');
    }
    return subject;
  }
}
