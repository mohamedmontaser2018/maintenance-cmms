import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/db/local_work_order.dart';
import '../../../core/db/outbox_change.dart';
import '../../../core/providers.dart';
import '../../authentication/presentation/auth_controller.dart';

/// Every action on this screen - recording labor, adding a material, and
/// completing the work order - is a pure local SQLite write via
/// WorkOrderLocalRepository. No action here makes a network call; the
/// technician can do all of this with the device in airplane mode, and the
/// change sits in the local outbox until "Sync Now" is tapped back on the
/// list screen.
class WorkOrderDetailScreen extends ConsumerStatefulWidget {
  final int workOrderId;

  const WorkOrderDetailScreen({super.key, required this.workOrderId});

  @override
  ConsumerState<WorkOrderDetailScreen> createState() => _WorkOrderDetailScreenState();
}

class _WorkOrderDetailScreenState extends ConsumerState<WorkOrderDetailScreen> {
  LocalWorkOrder? _workOrder;
  List<OutboxChange> _queuedChanges = [];
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final localRepo = ref.read(workOrderLocalRepositoryProvider);
    final wo = await localRepo.getWorkOrder(widget.workOrderId);
    final all = await localRepo.listAllChanges();
    if (!mounted) return;
    setState(() {
      _workOrder = wo;
      _queuedChanges = all.where((c) => c.workOrderId == widget.workOrderId).toList();
      _loading = false;
    });
  }

  Future<void> _addLabor() async {
    final hoursController = TextEditingController(text: '1.0');
    final ok = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Record labor (offline)'),
        content: TextField(
          controller: hoursController,
          keyboardType: const TextInputType.numberWithOptions(decimal: true),
          decoration: const InputDecoration(labelText: 'Hours worked'),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancel')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Save locally')),
        ],
      ),
    );
    if (ok != true) return;
    final userId = ref.read(authControllerProvider).userId;
    if (userId == null) return;
    final hours = double.tryParse(hoursController.text) ?? 1.0;
    await ref.read(workOrderLocalRepositoryProvider).addLaborOffline(
          workOrderId: widget.workOrderId,
          technicianId: userId,
          laborHours: hours,
          workDate: DateTime.now().toUtc().toIso8601String().substring(0, 10),
        );
    await _load();
  }

  Future<void> _addMaterial() async {
    final descController = TextEditingController(text: 'Replacement part');
    final qtyController = TextEditingController(text: '1');
    final ok = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Add material (offline)'),
        content: Column(mainAxisSize: MainAxisSize.min, children: [
          TextField(controller: descController, decoration: const InputDecoration(labelText: 'Description')),
          TextField(controller: qtyController, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Quantity')),
        ]),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancel')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Save locally')),
        ],
      ),
    );
    if (ok != true) return;
    final qty = double.tryParse(qtyController.text) ?? 1;
    await ref.read(workOrderLocalRepositoryProvider).addMaterialOffline(
          workOrderId: widget.workOrderId,
          itemDescription: descController.text,
          quantity: qty,
        );
    await _load();
  }

  Future<void> _complete() async {
    final notesController = TextEditingController(text: 'Repaired and tested OK.');
    final ok = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Complete work order (offline)'),
        content: TextField(controller: notesController, decoration: const InputDecoration(labelText: 'Completion notes'), maxLines: 3),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancel')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Complete')),
        ],
      ),
    );
    if (ok != true) return;
    await ref.read(workOrderLocalRepositoryProvider).completeWorkOrderOffline(
          workOrderId: widget.workOrderId,
          completionNotes: notesController.text,
        );
    await _load();
  }

  @override
  Widget build(BuildContext context) {
    if (_loading) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    final wo = _workOrder;
    if (wo == null) {
      return const Scaffold(body: Center(child: Text('Work order not found in local cache')));
    }
    return Scaffold(
      appBar: AppBar(title: Text(wo.woNumber)),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Text(wo.description ?? '', style: Theme.of(context).textTheme.bodyLarge),
          const SizedBox(height: 8),
          Chip(label: Text('Status: ${wo.status}')),
          const SizedBox(height: 16),
          Row(
            children: [
              Expanded(child: OutlinedButton.icon(onPressed: _addLabor, icon: const Icon(Icons.timer_outlined), label: const Text('Labor'))),
              const SizedBox(width: 8),
              Expanded(child: OutlinedButton.icon(onPressed: _addMaterial, icon: const Icon(Icons.inventory_2_outlined), label: const Text('Material'))),
            ],
          ),
          const SizedBox(height: 8),
          if (wo.status != 'COMPLETED')
            FilledButton.icon(onPressed: _complete, icon: const Icon(Icons.check_circle_outline), label: const Text('Complete work order')),
          const SizedBox(height: 24),
          Text('Queued offline changes (${_queuedChanges.length})', style: Theme.of(context).textTheme.titleMedium),
          ..._queuedChanges.map((c) => ListTile(
                dense: true,
                leading: Icon(_iconForStatus(c.syncStatus)),
                title: Text(c.entityType),
                subtitle: Text('${c.syncStatus}${c.syncMessage != null ? ' - ${c.syncMessage}' : ''}'),
              )),
        ],
      ),
    );
  }

  IconData _iconForStatus(String status) {
    switch (status) {
      case 'PENDING':
        return Icons.cloud_off_outlined;
      case 'APPLIED':
      case 'ALREADY_APPLIED':
        return Icons.cloud_done_outlined;
      case 'CONFLICT_CLIENT_WON':
        return Icons.priority_high;
      case 'CONFLICT_SERVER_WON':
        return Icons.warning_amber_outlined;
      default:
        return Icons.error_outline;
    }
  }
}
