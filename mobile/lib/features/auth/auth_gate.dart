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
  bool loading = true;
  bool authenticated = false;

  @override
  void initState() {
    super.initState();
    apiClient = ApiClient(authService: widget.authService);
    widget.authService.addListener(_handleAuthStateChanged);
    _restoreSession();
  }

  @override
  void dispose() {
    widget.authService.removeListener(_handleAuthStateChanged);
    super.dispose();
  }

  void _handleAuthStateChanged() {
    if (!mounted) return;
    setState(() => authenticated = widget.authService.isAuthenticated);
  }

  Future<void> _restoreSession() async {
    final restored = await widget.authService.restoreSession();
    if (!mounted) return;
    setState(() {
      authenticated = restored;
      loading = false;
    });
  }

  void _onLoggedIn() => setState(() => authenticated = true);
  void _onLoggedOut() => setState(() => authenticated = false);

  @override
  Widget build(BuildContext context) {
    if (loading) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    if (!authenticated) {
      return LoginScreen(
        authService: widget.authService,
        onLoggedIn: _onLoggedIn,
      );
    }
    return CheckerShell(
      apiClient: apiClient,
      authService: widget.authService,
      onLoggedOut: _onLoggedOut,
    );
  }
}
