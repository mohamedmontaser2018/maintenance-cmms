import 'package:sqflite/sqflite.dart';
import 'package:uuid/uuid.dart';

import '../../../core/db/app_database.dart';
import '../../../core/db/local_work_order.dart';
import '../../../core/db/outbox_change.dart';

/// Everything a field technician does while offline goes through this
/// repository: view assigned work orders, record labor/materials/meter
/// readings, and complete a work order. Every method here is a pure local
/// SQLite read or write - none of them make a network call. Writes that
/// represent a change the server needs to know about also queue a row in
/// outbox_changes with a fresh client-generated idempotency key; that queue
/// is drained later (when online) by SyncEngine.
class WorkOrderLocalRepository {
  final AppDatabase _appDb;
  final Uuid _uuid;

  WorkOrderLocalRepository(this._appDb, {Uuid? uuid}) : _uuid = uuid ?? const Uuid();

  Database get _db => _appDb.db;

  /// Upserts a batch of work orders (typically just downloaded from the
  /// server) into the local cache, replacing any existing cached copy.
  Future<void> cacheWorkOrders(List<LocalWorkOrder> workOrders) async {
    final batch = _db.batch();
    for (final wo in workOrders) {
      batch.insert('work_orders_local', wo.toMap(), conflictAlgorithm: ConflictAlgorithm.replace);
    }
    await batch.commit(noResult: true);
  }

  Future<List<LocalWorkOrder>> listAssignedWorkOrders() async {
    final rows = await _db.query('work_orders_local', orderBy: 'status ASC, id ASC');
    return rows.map(LocalWorkOrder.fromMap).toList();
  }

  Future<LocalWorkOrder?> getWorkOrder(int id) async {
    final rows = await _db.query('work_orders_local', where: 'id = ?', whereArgs: [id]);
    if (rows.isEmpty) return null;
    return LocalWorkOrder.fromMap(rows.first);
  }

  /// Replaces the local cache of one work order with the server's
  /// authoritative state - used after a sync response tells us the server
  /// value won a conflict, so the local cache doesn't keep showing a value
  /// that was rejected server-side.
  Future<void> overwriteFromServer(LocalWorkOrder serverState) async {
    await _db.insert('work_orders_local', serverState.toMap(), conflictAlgorithm: ConflictAlgorithm.replace);
  }

  /// Marks a work order COMPLETED locally - readable immediately, offline,
  /// by any screen that re-queries listAssignedWorkOrders() - and queues the
  /// matching WORK_ORDER_STATUS outbox change carrying the local cache's
  /// current server_updated_at as baseUpdatedAt (the snapshot the backend's
  /// conflict detection compares against).
  Future<String> completeWorkOrderOffline({
    required int workOrderId,
    required String completionNotes,
  }) async {
    return _db.transaction((txn) async {
      final rows = await txn.query('work_orders_local', where: 'id = ?', whereArgs: [workOrderId]);
      if (rows.isEmpty) {
        throw StateError('Work order $workOrderId is not cached locally - fetch it while online first.');
      }
      final current = LocalWorkOrder.fromMap(rows.first);
      final now = DateTime.now().toUtc().toIso8601String();

      await txn.update(
        'work_orders_local',
        {'status': 'COMPLETED', 'completion_notes': completionNotes},
        where: 'id = ?',
        whereArgs: [workOrderId],
      );

      final key = _uuid.v4();
      await _queueOutbox(
        txn,
        OutboxChange(
          idempotencyKey: key,
          clientSeq: await _nextSeq(txn),
          entityType: 'WORK_ORDER_STATUS',
          workOrderId: workOrderId,
          newStatus: 'COMPLETED',
          completionNotes: completionNotes,
          baseUpdatedAt: current.serverUpdatedAt,
          clientChangedAt: now,
          createdAt: now,
        ),
      );
      return key;
    });
  }

  Future<String> addMaterialOffline({
    required int workOrderId,
    required String itemDescription,
    required double quantity,
    double unitCost = 0,
  }) async {
    final now = DateTime.now().toUtc().toIso8601String();
    final key = _uuid.v4();
    await _db.transaction((txn) async {
      await _queueOutbox(
        txn,
        OutboxChange(
          idempotencyKey: key,
          clientSeq: await _nextSeq(txn),
          entityType: 'WORK_ORDER_MATERIAL',
          workOrderId: workOrderId,
          itemDescription: itemDescription,
          quantity: quantity,
          unitCost: unitCost,
          clientChangedAt: now,
          createdAt: now,
        ),
      );
    });
    return key;
  }

  Future<String> addLaborOffline({
    required int workOrderId,
    required int technicianId,
    required double laborHours,
    double hourlyRate = 0,
    required String workDate,
  }) async {
    final now = DateTime.now().toUtc().toIso8601String();
    final key = _uuid.v4();
    await _db.transaction((txn) async {
      await _queueOutbox(
        txn,
        OutboxChange(
          idempotencyKey: key,
          clientSeq: await _nextSeq(txn),
          entityType: 'WORK_ORDER_RESOURCE',
          workOrderId: workOrderId,
          technicianId: technicianId,
          laborHours: laborHours,
          hourlyRate: hourlyRate,
          workDate: workDate,
          clientChangedAt: now,
          createdAt: now,
        ),
      );
    });
    return key;
  }

  Future<String> recordMeterReadingOffline({
    required int assetMeterId,
    required double readingValue,
  }) async {
    final now = DateTime.now().toUtc().toIso8601String();
    final key = _uuid.v4();
    await _db.transaction((txn) async {
      await _queueOutbox(
        txn,
        OutboxChange(
          idempotencyKey: key,
          clientSeq: await _nextSeq(txn),
          entityType: 'METER_READING',
          assetMeterId: assetMeterId,
          readingValue: readingValue,
          clientChangedAt: now,
          createdAt: now,
        ),
      );
    });
    return key;
  }

  Future<List<OutboxChange>> listPendingChanges() async {
    final rows = await _db.query('outbox_changes', where: 'sync_status = ?', whereArgs: ['PENDING'], orderBy: 'client_seq ASC');
    return rows.map(OutboxChange.fromMap).toList();
  }

  Future<List<OutboxChange>> listAllChanges() async {
    final rows = await _db.query('outbox_changes', orderBy: 'client_seq ASC');
    return rows.map(OutboxChange.fromMap).toList();
  }

  Future<void> markSyncResult(String idempotencyKey, {required String result, String? message, int? entityId}) async {
    await _db.update(
      'outbox_changes',
      {'sync_status': result, 'sync_message': message, 'entity_id': entityId},
      where: 'idempotency_key = ?',
      whereArgs: [idempotencyKey],
    );
  }

  Future<int> _nextSeq(DatabaseExecutor txn) async {
    final result = await txn.rawQuery('SELECT COALESCE(MAX(client_seq), 0) + 1 AS next FROM outbox_changes');
    return result.first['next'] as int;
  }

  Future<void> _queueOutbox(DatabaseExecutor txn, OutboxChange change) async {
    await txn.insert('outbox_changes', change.toMap());
  }
}
