import '../models/sesion.dart';
import '../models/usuario.dart';
import 'api_client.dart';

/// Calls to the account endpoints of the backend (RF-11). See docs/api.md.
class AuthApi {
  AuthApi(this._api);

  final ApiClient _api;

  /// CU-01. Creates the account and returns the session already started.
  Future<Sesion> registrar({
    required String nombre,
    required String email,
    required String password,
  }) async {
    final json = await _api.post('/api/auth/register',
        {'nombre': nombre, 'email': email, 'password': password});
    return Sesion.fromJson(json as Map<String, dynamic>);
  }

  /// CU-02.
  Future<Sesion> iniciarSesion({
    required String email,
    required String password,
  }) async {
    final json = await _api.post('/api/auth/login', {'email': email, 'password': password});
    return Sesion.fromJson(json as Map<String, dynamic>);
  }

  Future<Usuario> obtenerUsuario(String token) async {
    final json = await _api.get('/api/usuarios/me', token: token);
    return Usuario.fromJson(json as Map<String, dynamic>);
  }
}
