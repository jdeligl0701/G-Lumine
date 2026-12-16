import 'dart:convert';

import 'package:glumine/data/auth_api.dart';
import 'package:glumine/data/sesion_storage.dart';
import 'package:glumine/logic/auth_controller.dart';
import 'package:glumine/models/sesion.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

/// Session storage in memory, instead of the phone's secure storage.
class MemoriaSesionStorage implements SesionStorage {
  Sesion? guardada;

  @override
  Future<Sesion?> leer() async => guardada;

  @override
  Future<void> guardar(Sesion sesion) async => guardada = sesion;

  @override
  Future<void> borrar() async => guardada = null;
}

/// Fake backend: answers like the real one (see docs/api.md).
/// Accounts: ana@mail.com / contrasena123.
class BackendFalso {
  bool sinConexion = false;
  final peticiones = <http.Request>[];

  late final client = MockClient((peticion) async {
    peticiones.add(peticion);
    if (sinConexion) throw http.ClientException('Connection refused');
    final cuerpo = peticion.body.isEmpty
        ? <String, dynamic>{}
        : jsonDecode(peticion.body) as Map<String, dynamic>;

    // Like the real backend: the email does not depend on capital letters
    final email = (cuerpo['email'] as String?)?.trim().toLowerCase();

    switch (peticion.url.path) {
      case '/api/auth/login':
        if (email == 'ana@mail.com' && cuerpo['password'] == 'contrasena123') {
          return _json(200, respuestaSesion());
        }
        return _json(401, {'status': 401, 'detail': 'El correo o la contraseña no son correctos'});
      case '/api/auth/register':
        if (email == 'ana@mail.com') {
          return _json(409, {'status': 409, 'detail': 'Ya existe una cuenta con ese correo'});
        }
        return _json(201, respuestaSesion(email: email!, nombre: cuerpo['nombre'] as String));
      case '/api/usuarios/me':
        if (peticion.headers['Authorization'] == 'Bearer token-valido') {
          return _json(200, usuarioJson(nombre: 'Ana actualizada'));
        }
        return _json(401, {});
    }
    return _json(404, {});
  });

  AuthController controlador(MemoriaSesionStorage storage) => AuthController(
        api: AuthApi(client: client, baseUrl: 'http://backend'),
        storage: storage,
      );

  static Map<String, dynamic> usuarioJson({String email = 'ana@mail.com', String nombre = 'Ana'}) => {
        'id': 1,
        'email': email,
        'nombre': nombre,
        'unidadGlucosa': 'MG_DL',
        'consentimientoEn': null,
        'avisoAceptadoEn': null,
        'creadoEn': '2026-12-16T09:00:00Z',
      };

  static Map<String, dynamic> respuestaSesion({String email = 'ana@mail.com', String nombre = 'Ana'}) => {
        'token': 'token-valido',
        'expiraEn': DateTime.now().add(const Duration(hours: 24)).toUtc().toIso8601String(),
        'usuario': usuarioJson(email: email, nombre: nombre),
      };

  static http.Response _json(int status, Object cuerpo) => http.Response.bytes(
        utf8.encode(jsonEncode(cuerpo)),
        status,
        headers: {'content-type': 'application/json; charset=utf-8'},
      );
}
