class AppConfig {
  AppConfig._();

  /// Override at build/run time with:
  /// `--dart-define=API_URL=https://test.letticket.live`.
  static const String apiUrl = String.fromEnvironment(
    'API_URL',
    defaultValue: 'https://test.letticket.live',
  );

  static String get normalizedApiUrl {
    final value = apiUrl.trim().replaceFirst(RegExp(r'/+$'), '');
    final uri = Uri.tryParse(value);
    if (uri == null || !uri.hasScheme || !uri.hasAuthority) {
      throw StateError('API_URL không hợp lệ: $apiUrl');
    }
    return value;
  }
}
