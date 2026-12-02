import 'package:flutter/material.dart';

import '../../core/constants/app_colors.dart';
import '../../core/services/api_client.dart';
import '../../core/services/auth_service.dart';
import 'dashboard/dashboard_screen.dart';
import 'history/history_screen.dart';
import 'profile/profile_screen.dart';
import 'scanner/scanner_screen.dart';

class CheckerShell extends StatefulWidget {
  const CheckerShell({
    super.key,
    required this.apiClient,
    required this.authService,
    required this.onLoggedOut,
  });

  final ApiClient apiClient;
  final AuthService authService;
  final VoidCallback onLoggedOut;

  @override
  State<CheckerShell> createState() => _CheckerShellState();
}

class _CheckerShellState extends State<CheckerShell> {
  int tab = 0;
  final checkedIn = <Map<String, dynamic>>[];

  @override
  Widget build(BuildContext context) {
    final pages = [
      DashboardScreen(apiClient: widget.apiClient, checkedIn: checkedIn),
      ScannerScreen(
        apiClient: widget.apiClient,
        onCheckedIn: (item) => setState(() => checkedIn.insert(0, item)),
      ),
      HistoryScreen(items: checkedIn),
      ProfileScreen(onLogout: logout),
    ];

    return Scaffold(
      // Chỉ mount màn hình hiện tại. Scanner cần quyền camera và không nên
      // được khởi tạo ngầm khi người dùng đang ở tab khác.
      body: pages[tab],
      bottomNavigationBar: NavigationBar(
        selectedIndex: tab,
        onDestinationSelected: (value) => setState(() => tab = value),
        backgroundColor: AppColors.surface,
        indicatorColor: AppColors.primary.withValues(alpha: .22),
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.grid_view_outlined),
            selectedIcon: Icon(Icons.grid_view),
            label: 'Tổng quan',
          ),
          NavigationDestination(
            icon: Icon(Icons.qr_code_scanner),
            label: 'Quét vé',
          ),
          NavigationDestination(icon: Icon(Icons.history), label: 'Lịch sử'),
          NavigationDestination(
            icon: Icon(Icons.person_outline),
            label: 'Tài khoản',
          ),
        ],
      ),
    );
  }

  Future<void> logout() async {
    await widget.authService.logout();
    if (!mounted) return;
    widget.onLoggedOut();
  }
}
