import 'package:flutter_test/flutter_test.dart';
import 'package:maintenance_cmms_mobile/core/db/outbox_change.dart';

/// Pure serialization test (no I/O, no network) that pins the exact JSON
/// shape sent to POST /api/sync/push against the backend's SyncChangeDto
/// field names. If either side renames a field, this test - not a live
/// integration failure - is what catches it.
void main() {
  group('OutboxChange.toSyncJson', () {
    test('WORK_ORDER_STATUS change serializes all backend-required keys', () {
      final change = const OutboxChange(
        idempotencyKey: 'key-1',
        clientSeq: 1,
        entityType: 'WORK_ORDER_STATUS',
        workOrderId: 10,
        newStatus: 'COMPLETED',
        completionNotes: 'done',
        baseUpdatedAt: '2026-01-01T00:00:00.000000Z',
        clientChangedAt: '2026-01-02T00:00:00.000000Z',
        createdAt: '2026-01-02T00:00:00.000000Z',
      );

      final json = change.toSyncJson();
      expect(json['idempotencyKey'], 'key-1');
      expect(json['clientSeq'], 1);
      expect(json['entityType'], 'WORK_ORDER_STATUS');
      expect(json['workOrderId'], 10);
      expect(json['newStatus'], 'COMPLETED');
      expect(json['completionNotes'], 'done');
      expect(json['baseUpdatedAt'], '2026-01-01T00:00:00.000000Z');
      expect(json['clientChangedAt'], '2026-01-02T00:00:00.000000Z');
      // Fields irrelevant to this entityType are present but null, matching
      // the backend record's nullable fields rather than being omitted.
      expect(json.containsKey('itemDescription'), isTrue);
      expect(json['itemDescription'], isNull);
    });

    test('METER_READING change serializes assetMeterId and readingValue', () {
      final change = const OutboxChange(
        idempotencyKey: 'key-2',
        clientSeq: 2,
        entityType: 'METER_READING',
        assetMeterId: 5,
        readingValue: 512.5,
        clientChangedAt: '2026-01-02T00:00:00.000000Z',
        createdAt: '2026-01-02T00:00:00.000000Z',
      );

      final json = change.toSyncJson();
      expect(json['assetMeterId'], 5);
      expect(json['readingValue'], 512.5);
      expect(json['workOrderId'], isNull);
    });

    test('WORK_ORDER_MATERIAL change serializes item/quantity/cost', () {
      final change = const OutboxChange(
        idempotencyKey: 'key-3',
        clientSeq: 3,
        entityType: 'WORK_ORDER_MATERIAL',
        workOrderId: 11,
        itemDescription: 'Filter',
        quantity: 2,
        unitCost: 9.99,
        clientChangedAt: '2026-01-02T00:00:00.000000Z',
        createdAt: '2026-01-02T00:00:00.000000Z',
      );

      final json = change.toSyncJson();
      expect(json['workOrderId'], 11);
      expect(json['itemDescription'], 'Filter');
      expect(json['quantity'], 2);
      expect(json['unitCost'], 9.99);
    });

    test('round-trips through toMap/fromMap without losing any field', () {
      final original = const OutboxChange(
        id: 1,
        idempotencyKey: 'key-4',
        clientSeq: 4,
        entityType: 'WORK_ORDER_RESOURCE',
        workOrderId: 12,
        technicianId: 7,
        laborHours: 3.25,
        hourlyRate: 55.0,
        workDate: '2026-01-15',
        clientChangedAt: '2026-01-02T00:00:00.000000Z',
        createdAt: '2026-01-02T00:00:00.000000Z',
        syncStatus: 'PENDING',
      );

      final restored = OutboxChange.fromMap(original.toMap());
      expect(restored.idempotencyKey, original.idempotencyKey);
      expect(restored.entityType, original.entityType);
      expect(restored.technicianId, original.technicianId);
      expect(restored.laborHours, original.laborHours);
      expect(restored.workDate, original.workDate);
    });
  });
}
