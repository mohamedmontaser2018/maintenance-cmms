import 'package:path/path.dart';
import 'package:sqflite/sqflite.dart';

/// Opens (and creates the schema for) the technician's on-device SQLite
/// database. This is a REAL local database - the app reads and writes
/// assigned work orders, materials, labor, and meter readings here with NO
/// network dependency, which is what makes offline operation genuine rather
/// than "cached until the network call fails".
///
/// Two tables:
///  - work_orders_local: a cache of work orders assigned to this technician,
///    refreshed whenever the app is online, readable/writable while offline.
///  - outbox_changes: the offline outbox - every offline edit is queued here
///    with a client-generated idempotency key BEFORE anything is sent over
///    the network. SyncEngine later drains this table against
///    POST /api/sync/push.
class AppDatabase {
  final Database db;

  AppDatabase._(this.db);

  static Future<AppDatabase> open({String? path}) async {
    final dbPath = path ?? join(await getDatabasesPath(), 'cmms_offline.db');
    final database = await openDatabase(
      dbPath,
      version: 1,
      onCreate: (db, version) => _createSchema(db),
    );
    return AppDatabase._(database);
  }

  /// Wraps an already-open [Database] (used by tests that open their own
  /// sqflite_common_ffi database, e.g. in-memory, and want AppDatabase's
  /// query helpers on top of it).
  static AppDatabase from(Database database) => AppDatabase._(database);

  static Future<void> _createSchema(Database db) async {
    await db.execute('''
      CREATE TABLE work_orders_local (
        id INTEGER PRIMARY KEY,
        wo_number TEXT NOT NULL,
        asset_id INTEGER NOT NULL,
        asset_tag TEXT,
        type TEXT NOT NULL,
        priority TEXT NOT NULL,
        assigned_to INTEGER,
        scheduled_date TEXT,
        due_date TEXT,
        description TEXT,
        completion_notes TEXT,
        status TEXT NOT NULL,
        server_updated_at TEXT NOT NULL,
        cached_at TEXT NOT NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE outbox_changes (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        idempotency_key TEXT NOT NULL UNIQUE,
        client_seq INTEGER NOT NULL,
        entity_type TEXT NOT NULL,
        work_order_id INTEGER,
        new_status TEXT,
        completion_notes TEXT,
        base_updated_at TEXT,
        item_description TEXT,
        quantity REAL,
        unit_cost REAL,
        technician_id INTEGER,
        labor_hours REAL,
        hourly_rate REAL,
        work_date TEXT,
        asset_meter_id INTEGER,
        reading_value REAL,
        client_changed_at TEXT NOT NULL,
        created_at TEXT NOT NULL,
        sync_status TEXT NOT NULL DEFAULT 'PENDING',
        sync_message TEXT,
        entity_id INTEGER
      )
    ''');
  }

  Future<void> close() => db.close();
}
