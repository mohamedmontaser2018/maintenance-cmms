import '../../../core/api/api_client.dart';
import '../../../core/db/outbox_change.dart';
import '../../workorders/data/work_order_local_repository.dart';
import '../domain/sync_run_result.dart';

/// Drains the offline outbox against the real backend's
/// POST /api/sync/push endpoint.
///
/// Idempotency: every queued change already carries the UUID it was created
/// with (see WorkOrderLocalRepository); if pushPendingChanges() is called
/// again after a dropped connection - or the exact same batch is retried -
/// the backend's sync_applied_changes ledger (UNIQUE on idempotency_key)
/// recognizes the replay and reports ALREADY_APPLIED instead of re-applying,
/// so nothing here needs its own client-side dedup beyond "don't re-queue
/// the same edit twice", which WorkOrderLocalRepository already avoids by
/// only ever queuing a change once per user action.
///
/// Conflicts: a WORK_ORDER_STATUS change can come back CONFLICT_CLIENT_WON
/// or CONFLICT_SERVER_WON (see backend SyncService for the field-level
/// last-write-wins policy). Either outcome is recorded against the outbox
/// row so the UI can show it. A SERVER-won conflict additionally means the
/// local cache's optimistic status change was wrong, so that work order's id
/// is surfaced via [SyncRunResult.workOrdersNeedingRefresh] - the caller
/// (SyncController, which also owns WorkOrderRemoteRepository) re-fetches it
/// and overwrites the local cache, keeping the device consistent with what
/// actually survived server-side.
class SyncEngine {
  final ApiClient _client;
  final WorkOrderLocalRepository _localRepo;

  SyncEngine(this._client, this._localRepo);

  Future<SyncRunResult> pushPendingChanges({required String deviceId}) async {
    final List<OutboxChange> pending = await _localRepo.listPendingChanges();
    if (pending.isEmpty) {
      return const SyncRunResult();
    }

    final response = await _client.post('/sync/push', {
      'deviceId': deviceId,
      'changes': pending.map((c) => c.toSyncJson()).toList(),
    });

    final results = (response['results'] as List).cast<Map<String, dynamic>>();
    int applied = 0, already = 0, clientWon = 0, serverWon = 0, errors = 0;
    final needsRefresh = <int>{};

    for (final r in results) {
      final key = r['idempotencyKey'] as String;
      final result = r['result'] as String;
      final message = r['message'] as String?;
      final entityId = r['entityId'] as int?;

      await _localRepo.markSyncResult(key, result: result, message: message, entityId: entityId);

      switch (result) {
        case 'APPLIED':
          applied++;
          break;
        case 'ALREADY_APPLIED':
          already++;
          break;
        case 'CONFLICT_CLIENT_WON':
          clientWon++;
          break;
        case 'CONFLICT_SERVER_WON':
          serverWon++;
          final change = pending.where((c) => c.idempotencyKey == key).firstOrNull;
          if (change?.workOrderId != null) {
            needsRefresh.add(change!.workOrderId!);
          }
          break;
        default:
          errors++;
      }
    }

    return SyncRunResult(
      pushed: pending.length,
      applied: applied,
      alreadyApplied: already,
      conflictsClientWon: clientWon,
      conflictsServerWon: serverWon,
      errors: errors,
      workOrdersNeedingRefresh: needsRefresh,
    );
  }
}

extension _FirstOrNull<T> on Iterable<T> {
  T? get firstOrNull => isEmpty ? null : first;
}
