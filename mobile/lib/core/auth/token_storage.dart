import 'package:shared_preferences/shared_preferences.dart';

/// Persists JWT access/refresh tokens and the logged-in user's id/device id
/// on-device. Kept separate from ApiClient so it can be swapped for
/// flutter_secure_storage without touching any feature code.
class TokenStorage {
  static const _accessKey = 'accessToken';
  static const _refreshKey = 'refreshToken';
  static const _userIdKey = 'userId';
  static const _deviceIdKey = 'deviceId';

  Future<void> save(String accessToken, String refreshToken, int userId) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_accessKey, accessToken);
    await prefs.setString(_refreshKey, refreshToken);
    await prefs.setInt(_userIdKey, userId);
  }

  Future<String?> readAccessToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_accessKey);
  }

  Future<String?> readRefreshToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_refreshKey);
  }

  Future<int?> readUserId() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getInt(_userIdKey);
  }

  /// Stable per-install device identifier used as the `deviceId` on every
  /// sync push - generated once and persisted, not tied to a hardware id.
  Future<String> readOrCreateDeviceId() async {
    final prefs = await SharedPreferences.getInstance();
    var id = prefs.getString(_deviceIdKey);
    if (id == null) {
      id = 'device-${DateTime.now().microsecondsSinceEpoch}';
      await prefs.setString(_deviceIdKey, id);
    }
    return id;
  }

  Future<void> clear() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_accessKey);
    await prefs.remove(_refreshKey);
    await prefs.remove(_userIdKey);
  }
}
