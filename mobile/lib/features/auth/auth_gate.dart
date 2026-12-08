import 'dart:async';

import 'package:flutter/material.dart';

import '../../core/services/api_client.dart';
import '../../core/services/auth_service.dart';
import '../checker/checker_shell.dart';
import 'login_screen.dart';

class AuthGate extends StatefulWidget {
  const AuthGate({super.key, required this.authService});

  final AuthService authService;

  @override
  State<AuthGate> createState() => _AuthGateState();
}

class _AuthGateState extends State<AuthGate> {
  late final ApiClient apiClient;

  @override
  void initState() {
    super.initState();
    apiClient = ApiClient(authService: widget.authService);
    unawaited(widget.authService.restoreSession());
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: widget.authService,
    builder: (context, _) => switch (widget.authService.status) {
      AuthStatus.initializing => const Scaffold(
        body: Center(child: CircularProgressIndicator()),
      ),
      AuthStatus.unauthenticated => LoginScreen(
        authService: widget.authService,
      ),
      AuthStatus.authenticated => CheckerShell(
        apiClient: apiClient,
        authService: widget.authService,
      ),
    },
  );
}
