import '../../../core/api/api_client.dart';
import '../../../core/db/local_work_order.dart';

/// The ONLINE half of the work order data path - fetches a technician's
/// assigned work orders from the real backend so they can be cached locally
/// before the technician goes offline. Nothing in WorkOrderLocalRepository
/// calls this; the split is deliberate so the offline read/write path never
/// accidentally depends on network reachability.
class WorkOrderRemoteRepository {
  final ApiClient _client;

  WorkOrderRemoteRepository(this._client);

  Future<List<LocalWorkOrder>> fetchAssignedWorkOrders(int technicianUserId) async {
    final json = await _client.get('/work-orders?assignedTo=$technicianUserId');
    return (json as List).map((e) => LocalWorkOrder.fromServerJson(e as Map<String, dynamic>)).toList();
  }

  Future<LocalWorkOrder> fetchWorkOrder(int id) async {
    final json = await _client.get('/work-orders/$id');
    return LocalWorkOrder.fromServerJson(json as Map<String, dynamic>);
  }
}
