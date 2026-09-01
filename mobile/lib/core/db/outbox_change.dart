/// One locally-queued offline change, mirroring the backend's SyncChangeDto
/// field-for-field (see MaintenanceCmmsApplication backend `SyncChangeDto`).
/// [idempotencyKey] is generated client-side (UUID v4) the moment the
/// technician makes the edit, WHILE OFFLINE - it travels with this row from
/// then on and is what lets the backend's /api/sync/push endpoint apply a
/// resubmitted (retried) batch exactly once.
class OutboxChange {
  final int? id;
  final String idempotencyKey;
  final int clientSeq;
  final String entityType; // WORK_ORDER_STATUS | WORK_ORDER_MATERIAL | WORK_ORDER_RESOURCE | METER_READING
  final int? workOrderId;
  final String? newStatus;
  final String? completionNotes;
  final String? baseUpdatedAt;
  final String? itemDescription;
  final double? quantity;
  final double? unitCost;
  final int? technicianId;
  final double? laborHours;
  final double? hourlyRate;
  final String? workDate;
  final int? assetMeterId;
  final double? readingValue;
  final String clientChangedAt;
  final String createdAt;
  final String syncStatus; // PENDING | APPLIED | ALREADY_APPLIED | CONFLICT_CLIENT_WON | CONFLICT_SERVER_WON | ERROR
  final String? syncMessage;
  final int? entityId;

  const OutboxChange({
    this.id,
    required this.idempotencyKey,
    required this.clientSeq,
    required this.entityType,
    this.workOrderId,
    this.newStatus,
    this.completionNotes,
    this.baseUpdatedAt,
    this.itemDescription,
    this.quantity,
    this.unitCost,
    this.technicianId,
    this.laborHours,
    this.hourlyRate,
    this.workDate,
    this.assetMeterId,
    this.readingValue,
    required this.clientChangedAt,
    required this.createdAt,
    this.syncStatus = 'PENDING',
    this.syncMessage,
    this.entityId,
  });

  Map<String, Object?> toMap() => {
        if (id != null) 'id': id,
        'idempotency_key': idempotencyKey,
        'client_seq': clientSeq,
        'entity_type': entityType,
        'work_order_id': workOrderId,
        'new_status': newStatus,
        'completion_notes': completionNotes,
        'base_updated_at': baseUpdatedAt,
        'item_description': itemDescription,
        'quantity': quantity,
        'unit_cost': unitCost,
        'technician_id': technicianId,
        'labor_hours': laborHours,
        'hourly_rate': hourlyRate,
        'work_date': workDate,
        'asset_meter_id': assetMeterId,
        'reading_value': readingValue,
        'client_changed_at': clientChangedAt,
        'created_at': createdAt,
        'sync_status': syncStatus,
        'sync_message': syncMessage,
        'entity_id': entityId,
      };

  static OutboxChange fromMap(Map<String, Object?> map) => OutboxChange(
        id: map['id'] as int?,
        idempotencyKey: map['idempotency_key'] as String,
        clientSeq: map['client_seq'] as int,
        entityType: map['entity_type'] as String,
        workOrderId: map['work_order_id'] as int?,
        newStatus: map['new_status'] as String?,
        completionNotes: map['completion_notes'] as String?,
        baseUpdatedAt: map['base_updated_at'] as String?,
        itemDescription: map['item_description'] as String?,
        quantity: (map['quantity'] as num?)?.toDouble(),
        unitCost: (map['unit_cost'] as num?)?.toDouble(),
        technicianId: map['technician_id'] as int?,
        laborHours: (map['labor_hours'] as num?)?.toDouble(),
        hourlyRate: (map['hourly_rate'] as num?)?.toDouble(),
        workDate: map['work_date'] as String?,
        assetMeterId: map['asset_meter_id'] as int?,
        readingValue: (map['reading_value'] as num?)?.toDouble(),
        clientChangedAt: map['client_changed_at'] as String,
        createdAt: map['created_at'] as String,
        syncStatus: map['sync_status'] as String,
        syncMessage: map['sync_message'] as String?,
        entityId: map['entity_id'] as int?,
      );

  /// JSON shape sent to POST /api/sync/push - field names MUST match the
  /// backend's SyncChangeDto record accessor names exactly (Jackson
  /// serializes/deserializes Java records by accessor name by default).
  Map<String, dynamic> toSyncJson() => {
        'idempotencyKey': idempotencyKey,
        'clientSeq': clientSeq,
        'entityType': entityType,
        'clientChangedAt': clientChangedAt,
        'workOrderId': workOrderId,
        'newStatus': newStatus,
        'completionNotes': completionNotes,
        'baseUpdatedAt': baseUpdatedAt,
        'itemDescription': itemDescription,
        'quantity': quantity,
        'unitCost': unitCost,
        'technicianId': technicianId,
        'laborHours': laborHours,
        'hourlyRate': hourlyRate,
        'workDate': workDate,
        'assetMeterId': assetMeterId,
        'readingValue': readingValue,
      };
}
