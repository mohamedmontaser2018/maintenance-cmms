import '../../../core/api/api_client.dart';
import '../domain/auth_result.dart';

class AuthRepository {
  final ApiClient _client;

  AuthRepository(this._client);

  Future<AuthResult> login(String username, String password) async {
    final json = await _client.post('/auth/login', {
      'username': username,
      'password': password,
    });
    return AuthResult.fromJson(json as Map<String, dynamic>);
  }
}
