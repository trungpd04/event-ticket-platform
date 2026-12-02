import 'package:flutter/material.dart';

import 'app.dart';
import 'core/services/auth_service.dart';
import 'core/services/token_storage.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(
    LetTicketApp(authService: AuthService(tokenStorage: const TokenStorage())),
  );
}
