import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import '../config/api_config.dart';
import '../models/sesion.dart';
import '../models/usuario.dart';
import 'api_exception.dart';

/// Calls to the account endpoints of the backend (RF-11). See docs/api.md.
class AuthApi {
  AuthApi({http.Client? client, this.baseUrl = apiUrl})
      : _client = client ?? http.Client();

  final http.Client _client;
  final String baseUrl;

  static const _timeout = Duration(seconds: 10);
  static const _json = {'Content-Type': 'application/json; charset=utf-8'};

  /// CU-01. Creates the account and returns the session already started.
  Future<Sesion> registrar({
    required String nombre,
    required String email,
    required String password,
  }) async {
    final respuesta = await _enviar(() => _client.post(
          _url('/api/auth/register'),
          headers: _json,
          body: jsonEncode(
              {'nombre': nombre, 'email': email, 'password': password}),
        ));
    return Sesion.fromJson(_cuerpo(respuesta));
  }

  /// CU-02.
  Future<Sesion> iniciarSesion({
    required String email,
    required String password,
  }) async {
    final respuesta = await _enviar(() => _client.post(
          _url('/api/auth/login'),
          headers: _json,
          body: jsonEncode({'email': email, 'password': password}),
        ));
    return Sesion.fromJson(_cuerpo(respuesta));
  }

  Future<Usuario> obtenerUsuario(String token) async {
    final respuesta = await _enviar(() => _client.get(
          _url('/api/usuarios/me'),
          headers: {'Authorization': 'Bearer $token'},
        ));
    return Usuario.fromJson(_cuerpo(respuesta));
  }

  Uri _url(String ruta) => Uri.parse('$baseUrl$ruta');

  /// Sends the request and turns network failures and error answers into [ApiException].
  Future<http.Response> _enviar(Future<http.Response> Function() peticion) async {
    final http.Response respuesta;
    try {
      respuesta = await peticion().timeout(_timeout);
    } on TimeoutException {
      throw const SinConexionException();
    } on http.ClientException {
      // Also covers SocketException: no network or server off
      throw const SinConexionException();
    }
    if (respuesta.statusCode >= 400) {
      throw _error(respuesta);
    }
    return respuesta;
  }

  Map<String, dynamic> _cuerpo(http.Response respuesta) =>
      jsonDecode(utf8.decode(respuesta.bodyBytes)) as Map<String, dynamic>;

  ApiException _error(http.Response respuesta) {
    String mensaje = 'Ha ocurrido un error. Inténtalo de nuevo.';
    Map<String, String> errores = const {};
    try {
      final json = _cuerpo(respuesta);
      if (json['detail'] is String) mensaje = json['detail'] as String;
      if (json['errores'] is Map) {
        errores = (json['errores'] as Map).map(
          (campo, texto) => MapEntry(campo.toString(), texto.toString()),
        );
      }
    } on FormatException {
      // The body is not JSON: keep the generic message
    }
    return ApiException(respuesta.statusCode, mensaje, errores: errores);
  }
}
