import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/providers.dart';
import '../domain/sync_run_result.dart';

/// Riverpod state for the "Sync Now" action: drains the offline outbox
/// against the real backend, then - for any work order whose offline status
/// change lost a conflict - re-fetches that work order and overwrites the
/// local cache so the device reflects what actually survived server-side.
class SyncController extends StateNotifier<AsyncValue<SyncRunResult?>> {
  final Ref _ref;

  SyncController(this._ref) : super(const AsyncValue.data(null));

  Future<void> syncNow() async {
    state = const AsyncValue.loading();
    try {
      final deviceId = await _ref.read(tokenStorageProvider).readOrCreateDeviceId();
      final result = await _ref.read(syncEngineProvider).pushPendingChanges(deviceId: deviceId);

      final remoteRepo = _ref.read(workOrderRemoteRepositoryProvider);
      final localRepo = _ref.read(workOrderLocalRepositoryProvider);
      for (final workOrderId in result.workOrdersNeedingRefresh) {
        final fresh = await remoteRepo.fetchWorkOrder(workOrderId);
        await localRepo.overwriteFromServer(fresh);
      }

      state = AsyncValue.data(result);
    } catch (e, st) {
      state = AsyncValue.error(e, st);
    }
  }

  /// Downloads this technician's assigned work orders and refreshes the
  /// local cache - call while online (e.g. pull-to-refresh, or right after
  /// login) so there is something to work with once offline.
  Future<void> refreshAssignedWorkOrders(int technicianUserId) async {
    final remoteRepo = _ref.read(workOrderRemoteRepositoryProvider);
    final localRepo = _ref.read(workOrderLocalRepositoryProvider);
    final workOrders = await remoteRepo.fetchAssignedWorkOrders(technicianUserId);
    await localRepo.cacheWorkOrders(workOrders);
  }
}

final syncControllerProvider = StateNotifierProvider<SyncController, AsyncValue<SyncRunResult?>>((ref) {
  return SyncController(ref);
});
