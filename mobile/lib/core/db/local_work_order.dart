/// Locally-cached copy of a work order assigned to this technician.
///
/// [serverUpdatedAt] is the server's `updated_at` snapshot captured the last
/// time this row was fetched/synced from the backend (ISO-8601 UTC string).
/// It is what gets sent back as `baseUpdatedAt` on the next offline status
/// change so the backend's SyncService can tell whether the server row was
/// also modified (e.g. by a dispatcher) while this device was offline - see
/// the backend's SyncService javadoc for the full conflict policy this
/// value feeds into.
class LocalWorkOrder {
  final int id;
  final String woNumber;
  final int assetId;
  final String? assetTag;
  final String type;
  final String priority;
  final int? assignedTo;
  final String? scheduledDate;
  final String? dueDate;
  final String? description;
  final String? completionNotes;
  final String status;
  final String serverUpdatedAt;
  final String cachedAt;

  const LocalWorkOrder({
    required this.id,
    required this.woNumber,
    required this.assetId,
    this.assetTag,
    required this.type,
    required this.priority,
    this.assignedTo,
    this.scheduledDate,
    this.dueDate,
    this.description,
    this.completionNotes,
    required this.status,
    required this.serverUpdatedAt,
    required this.cachedAt,
  });

  LocalWorkOrder copyWith({String? status, String? completionNotes}) {
    return LocalWorkOrder(
      id: id,
      woNumber: woNumber,
      assetId: assetId,
      assetTag: assetTag,
      type: type,
      priority: priority,
      assignedTo: assignedTo,
      scheduledDate: scheduledDate,
      dueDate: dueDate,
      description: description,
      completionNotes: completionNotes ?? this.completionNotes,
      status: status ?? this.status,
      serverUpdatedAt: serverUpdatedAt,
      cachedAt: cachedAt,
    );
  }

  Map<String, Object?> toMap() => {
        'id': id,
        'wo_number': woNumber,
        'asset_id': assetId,
        'asset_tag': assetTag,
        'type': type,
        'priority': priority,
        'assigned_to': assignedTo,
        'scheduled_date': scheduledDate,
        'due_date': dueDate,
        'description': description,
        'completion_notes': completionNotes,
        'status': status,
        'server_updated_at': serverUpdatedAt,
        'cached_at': cachedAt,
      };

  static LocalWorkOrder fromMap(Map<String, Object?> map) => LocalWorkOrder(
        id: map['id'] as int,
        woNumber: map['wo_number'] as String,
        assetId: map['asset_id'] as int,
        assetTag: map['asset_tag'] as String?,
        type: map['type'] as String,
        priority: map['priority'] as String,
        assignedTo: map['assigned_to'] as int?,
        scheduledDate: map['scheduled_date'] as String?,
        dueDate: map['due_date'] as String?,
        description: map['description'] as String?,
        completionNotes: map['completion_notes'] as String?,
        status: map['status'] as String,
        serverUpdatedAt: map['server_updated_at'] as String,
        cachedAt: map['cached_at'] as String,
      );

  static LocalWorkOrder fromServerJson(Map<String, dynamic> json) => LocalWorkOrder(
        id: json['id'] as int,
        woNumber: json['woNumber'] as String,
        assetId: json['assetId'] as int,
        assetTag: json['assetTag'] as String?,
        type: json['type'] as String,
        priority: json['priority'] as String,
        assignedTo: json['assignedTo'] as int?,
        scheduledDate: json['scheduledDate'] as String?,
        dueDate: json['dueDate'] as String?,
        description: json['description'] as String?,
        completionNotes: json['completionNotes'] as String?,
        status: json['status'] as String,
        serverUpdatedAt: json['updatedAt'] as String,
        cachedAt: DateTime.now().toUtc().toIso8601String(),
      );
}
