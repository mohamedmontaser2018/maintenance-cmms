class AuthResult {
  final String accessToken;
  final String refreshToken;
  final String username;
  final int userId;
  final List<String> permissions;

  const AuthResult({
    required this.accessToken,
    required this.refreshToken,
    required this.username,
    required this.userId,
    required this.permissions,
  });

  factory AuthResult.fromJson(Map<String, dynamic> json) => AuthResult(
        accessToken: json['accessToken'] as String,
        refreshToken: json['refreshToken'] as String,
        username: json['username'] as String,
        userId: json['userId'] as int,
        permissions: (json['permissions'] as List).cast<String>(),
      );
}
