import 'package:flutter/material.dart';

import 'core/services/auth_service.dart';
import 'core/theme/app_theme.dart';
import 'features/auth/auth_gate.dart';

class LetTicketApp extends StatelessWidget {
  const LetTicketApp({super.key, required this.authService});

  final AuthService authService;

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'LetTicket Checker',
    debugShowCheckedModeBanner: false,
    theme: AppTheme.dark,
    home: AuthGate(authService: authService),
  );
}
