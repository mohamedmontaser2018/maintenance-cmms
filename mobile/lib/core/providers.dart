import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'api/api_client.dart';
import 'auth/token_storage.dart';
import 'db/app_database.dart';
import '../features/workorders/data/work_order_local_repository.dart';
import '../features/workorders/data/work_order_remote_repository.dart';
import '../features/sync/data/sync_engine.dart';

/// Backend base URL. 10.0.2.2 is the Android emulator's alias for the host
/// machine's localhost; override via --dart-define=API_BASE_URL=... for a
/// physical device or a different host.
const _defaultBaseUrl = String.fromEnvironment('API_BASE_URL', defaultValue: 'http://10.0.2.2:8080/api');

final apiClientProvider = Provider<ApiClient>((ref) => ApiClient(baseUrl: _defaultBaseUrl));

final tokenStorageProvider = Provider<TokenStorage>((ref) => TokenStorage());

/// Overridden in main() with the real, already-opened AppDatabase instance
/// (opening it is async, so it happens once before runApp rather than on
/// every widget rebuild).
final appDatabaseProvider = Provider<AppDatabase>((ref) {
  throw UnimplementedError('appDatabaseProvider must be overridden in main() with an opened AppDatabase');
});

final workOrderLocalRepositoryProvider = Provider<WorkOrderLocalRepository>((ref) {
  return WorkOrderLocalRepository(ref.read(appDatabaseProvider));
});

final workOrderRemoteRepositoryProvider = Provider<WorkOrderRemoteRepository>((ref) {
  return WorkOrderRemoteRepository(ref.read(apiClientProvider));
});

final syncEngineProvider = Provider<SyncEngine>((ref) {
  return SyncEngine(
    ref.read(apiClientProvider),
    ref.read(workOrderLocalRepositoryProvider),
  );
});
