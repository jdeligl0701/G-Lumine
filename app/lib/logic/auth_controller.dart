import 'package:material_ui/material_ui.dart';

import '../data/api_exception.dart';
import '../data/auth_api.dart';
import '../data/sesion_storage.dart';
import '../models/sesion.dart';
import '../models/usuario.dart';

/// State of the session for the whole app (RF-11).
///
/// The screens listen to it: when [sesion] changes, the app shows the login
/// or the home screen (see AuthGate in main.dart).
class AuthController extends ChangeNotifier {
  AuthController({required this._api, required this._storage});

  final AuthApi _api;
  final SesionStorage _storage;

  Sesion? _sesion;
  bool _cargando = true;

  Sesion? get sesion => _sesion;
  Usuario? get usuario => _sesion?.usuario;
  bool get haySesion => _sesion != null;

  /// True while the saved session is being read when the app opens.
  bool get cargando => _cargando;

  /// Recovers the saved session when the app opens.
  Future<void> iniciar() async {
    final guardada = await _storage.leer();
    if (guardada != null && !guardada.estaCaducada()) {
      _sesion = guardada;
    } else if (guardada != null) {
      await _storage.borrar();
    }
    _cargando = false;
    notifyListeners();
    if (_sesion != null) await _actualizarUsuario();
  }

  /// CU-02. Throws [ApiException] if the data is wrong or there is no connection.
  Future<void> iniciarSesion(String email, String password) async {
    final sesion = await _api.iniciarSesion(email: email.trim(), password: password);
    await _empezar(sesion);
  }

  /// CU-01. Throws [ApiException] if the data is not valid or the email already exists.
  Future<void> registrar(String nombre, String email, String password) async {
    final sesion = await _api.registrar(
      nombre: nombre.trim(),
      email: email.trim(),
      password: password,
    );
    await _empezar(sesion);
  }

  /// CU-18. The token is stateless, so it is enough to forget it on the phone.
  Future<void> cerrarSesion() async {
    _sesion = null;
    await _storage.borrar();
    notifyListeners();
  }

  Future<void> _empezar(Sesion sesion) async {
    await _storage.guardar(sesion);
    _sesion = sesion;
    notifyListeners();
  }

  /// Refreshes the user data. Without connection the saved data is kept (RNF-03);
  /// if the server rejects the token (expired, account deleted), the session ends.
  Future<void> _actualizarUsuario() async {
    final actual = _sesion;
    if (actual == null) return;
    try {
      final usuario = await _api.obtenerUsuario(actual.token);
      if (!identical(_sesion, actual)) return; // The session changed meanwhile
      await _empezar(actual.conUsuario(usuario));
    } on SinConexionException {
      // Offline: keep working with the saved session
    } on ApiException catch (e) {
      if ((e.status == 401 || e.status == 404) && identical(_sesion, actual)) {
        await cerrarSesion();
      }
    }
  }
}
