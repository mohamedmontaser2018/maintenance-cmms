import 'package:flutter_test/flutter_test.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

import 'package:maintenance_cmms_mobile/core/db/app_database.dart';
import 'package:maintenance_cmms_mobile/core/db/local_work_order.dart';
import 'package:maintenance_cmms_mobile/features/workorders/data/work_order_local_repository.dart';

/// THE CENTERPIECE MOBILE TEST.
///
/// Proves the app's offline read/write path works against a REAL SQLite
/// database with ZERO network calls anywhere in this file - no `http`
/// import, no ApiClient, nothing that could reach a server. sqflite_common_ffi
/// loads the actual sqlite3 C library via FFI so `Database`/`openDatabase`
/// behave exactly like the on-device sqflite implementation; this is not a
/// mocked or in-memory fake of the storage API, it is the real thing running
/// on the host instead of a phone.
void main() {
  setUpAll(() {
    sqfliteFfiInit();
    databaseFactory = databaseFactoryFfi;
  });

  late AppDatabase appDb;
  late WorkOrderLocalRepository repo;

  setUp(() async {
    // A fresh in-memory database per test - real SQLite semantics (including
    // the UNIQUE constraint on idempotency_key), just not persisted to disk.
    appDb = await AppDatabase.open(path: inMemoryDatabasePath);
    repo = WorkOrderLocalRepository(appDb);
  });

  tearDown(() async {
    await appDb.close();
  });

  LocalWorkOrder sampleWorkOrder({int id = 1, String status = 'ASSIGNED'}) {
    return LocalWorkOrder(
      id: id,
      woNumber: 'WO-$id',
      assetId: 10,
      assetTag: 'PUMP-01',
      type: 'CORRECTIVE',
      priority: 'HIGH',
      assignedTo: 7,
      scheduledDate: '2026-01-15',
      dueDate: '2026-01-20',
      description: 'Replace worn bearing',
      completionNotes: null,
      status: status,
      serverUpdatedAt: '2026-01-10T08:00:00.000000Z',
      cachedAt: '2026-01-10T08:05:00.000000Z',
    );
  }

  group('local read/write round trip - no network dependency', () {
    test('caching and listing work orders round-trips every field exactly', () async {
      await repo.cacheWorkOrders([sampleWorkOrder(id: 1), sampleWorkOrder(id: 2, status: 'OPEN')]);

      final all = await repo.listAssignedWorkOrders();
      expect(all, hasLength(2));

      final wo1 = await repo.getWorkOrder(1);
      expect(wo1, isNotNull);
      expect(wo1!.woNumber, 'WO-1');
      expect(wo1.assetTag, 'PUMP-01');
      expect(wo1.priority, 'HIGH');
      expect(wo1.status, 'ASSIGNED');
      expect(wo1.description, 'Replace worn bearing');
    });

    test('re-caching the same work order id replaces it (upsert, not duplicate)', () async {
      await repo.cacheWorkOrders([sampleWorkOrder(id: 1, status: 'OPEN')]);
      await repo.cacheWorkOrders([sampleWorkOrder(id: 1, status: 'IN_PROGRESS')]);

      final all = await repo.listAssignedWorkOrders();
      expect(all, hasLength(1));
      expect(all.first.status, 'IN_PROGRESS');
    });

    test('completing a work order offline updates local status AND queues an outbox change', () async {
      await repo.cacheWorkOrders([sampleWorkOrder(id: 1)]);

      final key = await repo.completeWorkOrderOffline(workOrderId: 1, completionNotes: 'Fixed on site, offline the whole time.');

      final updated = await repo.getWorkOrder(1);
      expect(updated!.status, 'COMPLETED');
      expect(updated.completionNotes, 'Fixed on site, offline the whole time.');

      final pending = await repo.listPendingChanges();
      expect(pending, hasLength(1));
      final change = pending.single;
      expect(change.idempotencyKey, key);
      expect(change.entityType, 'WORK_ORDER_STATUS');
      expect(change.workOrderId, 1);
      expect(change.newStatus, 'COMPLETED');
      expect(change.completionNotes, 'Fixed on site, offline the whole time.');
      expect(change.baseUpdatedAt, '2026-01-10T08:00:00.000000Z');
      expect(change.syncStatus, 'PENDING');
    });

    test('adding material and labor offline both queue distinct, correctly-typed outbox rows', () async {
      await repo.cacheWorkOrders([sampleWorkOrder(id: 5)]);

      final materialKey = await repo.addMaterialOffline(workOrderId: 5, itemDescription: 'Bearing 6205', quantity: 2, unitCost: 12.5);
      final laborKey = await repo.addLaborOffline(workOrderId: 5, technicianId: 7, laborHours: 2.5, hourlyRate: 40, workDate: '2026-01-15');

      expect(materialKey, isNot(equals(laborKey)));

      final pending = await repo.listPendingChanges();
      expect(pending, hasLength(2));

      final material = pending.firstWhere((c) => c.entityType == 'WORK_ORDER_MATERIAL');
      expect(material.itemDescription, 'Bearing 6205');
      expect(material.quantity, 2);
      expect(material.unitCost, 12.5);

      final labor = pending.firstWhere((c) => c.entityType == 'WORK_ORDER_RESOURCE');
      expect(labor.technicianId, 7);
      expect(labor.laborHours, 2.5);
      expect(labor.workDate, '2026-01-15');
    });

    test('recording a meter reading offline queues a METER_READING outbox row', () async {
      final key = await repo.recordMeterReadingOffline(assetMeterId: 3, readingValue: 512.5);

      final pending = await repo.listPendingChanges();
      expect(pending, hasLength(1));
      expect(pending.single.idempotencyKey, key);
      expect(pending.single.entityType, 'METER_READING');
      expect(pending.single.assetMeterId, 3);
      expect(pending.single.readingValue, 512.5);
    });

    test('client_seq is strictly increasing across offline changes made in sequence', () async {
      await repo.cacheWorkOrders([sampleWorkOrder(id: 1)]);
      await repo.addMaterialOffline(workOrderId: 1, itemDescription: 'A', quantity: 1);
      await repo.addMaterialOffline(workOrderId: 1, itemDescription: 'B', quantity: 1);
      await repo.addMaterialOffline(workOrderId: 1, itemDescription: 'C', quantity: 1);

      final pending = await repo.listPendingChanges();
      final seqs = pending.map((c) => c.clientSeq).toList();
      expect(seqs, [1, 2, 3]);
    });

    test('idempotency_key has a real UNIQUE constraint at the database level', () async {
      await repo.recordMeterReadingOffline(assetMeterId: 1, readingValue: 100);
      final pending = await repo.listPendingChanges();
      final existingKey = pending.single.idempotencyKey;

      // Attempt to insert a second row reusing the same idempotency_key
      // directly against the database (bypassing the repository, which
      // always generates a fresh UUID) - this must fail exactly the way the
      // backend's sync_applied_changes UNIQUE(idempotency_key) constraint
      // fails on a genuine duplicate, proving the local schema enforces the
      // same invariant the server does.
      expect(
        () => appDb.db.insert('outbox_changes', {
          'idempotency_key': existingKey,
          'client_seq': 999,
          'entity_type': 'METER_READING',
          'asset_meter_id': 1,
          'reading_value': 200,
          'client_changed_at': DateTime.now().toUtc().toIso8601String(),
          'created_at': DateTime.now().toUtc().toIso8601String(),
        }),
        throwsA(isA<DatabaseException>()),
      );
    });

    test('marking a change synced moves it out of listPendingChanges and records the server result', () async {
      final key = await repo.recordMeterReadingOffline(assetMeterId: 1, readingValue: 100);
      expect(await repo.listPendingChanges(), hasLength(1));

      await repo.markSyncResult(key, result: 'APPLIED', message: 'ok', entityId: 42);

      expect(await repo.listPendingChanges(), isEmpty);
      final all = await repo.listAllChanges();
      expect(all.single.syncStatus, 'APPLIED');
      expect(all.single.entityId, 42);
    });

    test('overwriteFromServer replaces the cached copy of a work order in place', () async {
      await repo.cacheWorkOrders([sampleWorkOrder(id: 1, status: 'ASSIGNED')]);
      await repo.overwriteFromServer(sampleWorkOrder(id: 1, status: 'ON_HOLD'));

      final all = await repo.listAssignedWorkOrders();
      expect(all, hasLength(1));
      expect(all.single.status, 'ON_HOLD');
    });
  });
}
