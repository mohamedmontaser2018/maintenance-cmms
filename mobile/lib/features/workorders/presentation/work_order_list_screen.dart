import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/db/local_work_order.dart';
import '../../../core/providers.dart';
import '../../authentication/presentation/auth_controller.dart';
import '../../authentication/presentation/logout_button.dart';
import '../../sync/presentation/sync_controller.dart';
import 'work_order_detail_screen.dart';

/// Shows the technician's locally-cached assigned work orders. This screen
/// reads ONLY from the local SQLite cache (WorkOrderLocalRepository) - it
/// renders identically whether or not the device currently has connectivity,
/// which is the point: the technician can review and act on their work list
/// in a basement, an elevator, or a dead zone.
class WorkOrderListScreen extends ConsumerStatefulWidget {
  const WorkOrderListScreen({super.key});

  @override
  ConsumerState<WorkOrderListScreen> createState() => _WorkOrderListScreenState();
}

class _WorkOrderListScreenState extends ConsumerState<WorkOrderListScreen> {
  List<LocalWorkOrder> _workOrders = [];
  int _pendingOutboxCount = 0;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _loadFromLocalDb();
  }

  Future<void> _loadFromLocalDb() async {
    final localRepo = ref.read(workOrderLocalRepositoryProvider);
    final workOrders = await localRepo.listAssignedWorkOrders();
    final pending = await localRepo.listPendingChanges();
    if (!mounted) return;
    setState(() {
      _workOrders = workOrders;
      _pendingOutboxCount = pending.length;
      _loading = false;
    });
  }

  Future<void> _pullFromServer() async {
    final userId = ref.read(authControllerProvider).userId;
    if (userId == null) return;
    try {
      await ref.read(syncControllerProvider.notifier).refreshAssignedWorkOrders(userId);
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text('Could not reach server: $e')));
      }
    }
    await _loadFromLocalDb();
  }

  Future<void> _syncNow() async {
    await ref.read(syncControllerProvider.notifier).syncNow();
    final result = ref.read(syncControllerProvider).valueOrNull;
    if (result != null && mounted) {
      final parts = <String>[];
      if (result.applied > 0) parts.add('${result.applied} applied');
      if (result.alreadyApplied > 0) parts.add('${result.alreadyApplied} already applied');
      if (result.conflictsClientWon > 0) parts.add('${result.conflictsClientWon} conflicts (yours won)');
      if (result.conflictsServerWon > 0) parts.add('${result.conflictsServerWon} conflicts (server won)');
      if (result.errors > 0) parts.add('${result.errors} errors');
      final message = parts.isEmpty ? 'Nothing to sync' : parts.join(', ');
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(message)));
    }
    await _loadFromLocalDb();
  }

  @override
  Widget build(BuildContext context) {
    final syncState = ref.watch(syncControllerProvider);
    return Scaffold(
      appBar: AppBar(
        title: const Text('My Work Orders'),
        actions: [
          const LogoutButton(),
          IconButton(onPressed: _pullFromServer, icon: const Icon(Icons.cloud_download_outlined), tooltip: 'Download assigned work orders'),
          Stack(
            children: [
              IconButton(
                onPressed: syncState.isLoading ? null : _syncNow,
                icon: syncState.isLoading
                    ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
                    : const Icon(Icons.sync),
                tooltip: 'Sync Now',
              ),
              if (_pendingOutboxCount > 0)
                Positioned(
                  right: 6,
                  top: 6,
                  child: CircleAvatar(radius: 8, backgroundColor: Colors.orange, child: Text('$_pendingOutboxCount', style: const TextStyle(fontSize: 10, color: Colors.white))),
                ),
            ],
          ),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _loadFromLocalDb,
              child: _workOrders.isEmpty
                  ? ListView(children: const [
                      Padding(
                        padding: EdgeInsets.all(32),
                        child: Text('No work orders cached locally yet. Tap the download icon while online.', textAlign: TextAlign.center),
                      ),
                    ])
                  : ListView.separated(
                      itemCount: _workOrders.length,
                      separatorBuilder: (_, __) => const Divider(height: 1),
                      itemBuilder: (context, index) {
                        final wo = _workOrders[index];
                        return ListTile(
                          leading: CircleAvatar(child: Text(wo.priority.substring(0, 1))),
                          title: Text('${wo.woNumber} - ${wo.assetTag ?? 'Asset #${wo.assetId}'}'),
                          subtitle: Text('${wo.type} - ${wo.status}${wo.description != null ? '\n${wo.description}' : ''}'),
                          isThreeLine: wo.description != null,
                          onTap: () async {
                            await Navigator.of(context).push(MaterialPageRoute(builder: (_) => WorkOrderDetailScreen(workOrderId: wo.id)));
                            await _loadFromLocalDb();
                          },
                        );
                      },
                    ),
            ),
    );
  }
}
