import 'package:flutter/material.dart';

import '../../features/workorders/presentation/work_order_list_screen.dart';

/// Single-screen shell for now (the mobile app's scope is deliberately
/// narrow: a technician's assigned work orders and the offline sync flow).
class HomeShell extends StatelessWidget {
  const HomeShell({super.key});

  @override
  Widget build(BuildContext context) {
    return const WorkOrderListScreen();
  }
}
