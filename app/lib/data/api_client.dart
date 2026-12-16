import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import '../config/api_config.dart';
import 'api_exception.dart';

/// Sends the requests to the backend and turns its errors into [ApiException].
/// Shared by AuthApi and RecetaApi.
class ApiClient {
  ApiClient({http.Client? client, this.baseUrl = apiUrl})
      : _client = client ?? http.Client();

  final http.Client _client;
  final String baseUrl;

  static const _timeout = Duration(seconds: 10);

  /// GET. [query] values can be lists: `{'necesidad': ['VEGANA', 'DIABETES']}`
  /// becomes `?necesidad=VEGANA&necesidad=DIABETES`. Null or empty values are left out.
  Future<dynamic> get(String ruta, {String? token, Map<String, Object?> query = const {}}) =>
      _enviar(() => _client.get(_url(ruta, query), headers: _cabeceras(token)));

  Future<dynamic> post(String ruta, Map<String, Object?> cuerpo, {String? token}) =>
      _enviar(() => _client.post(
            _url(ruta, const {}),
            headers: {..._cabeceras(token), 'Content-Type': 'application/json; charset=utf-8'},
            body: jsonEncode(cuerpo),
          ));

  Uri _url(String ruta, Map<String, Object?> query) {
    final parametros = <String, dynamic>{};
    query.forEach((nombre, valor) {
      if (valor == null) return;
      if (valor is Iterable) {
        final lista = valor.map((v) => v.toString()).toList();
        if (lista.isNotEmpty) parametros[nombre] = lista;
      } else if (valor.toString().isNotEmpty) {
        parametros[nombre] = valor.toString();
      }
    });
    final url = Uri.parse('$baseUrl$ruta');
    return parametros.isEmpty ? url : url.replace(queryParameters: parametros);
  }

  Map<String, String> _cabeceras(String? token) =>
      {if (token != null) 'Authorization': 'Bearer $token'};

  /// Sends the request; network failures become [SinConexionException] and error answers [ApiException].
  Future<dynamic> _enviar(Future<http.Response> Function() peticion) async {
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
    if (respuesta.bodyBytes.isEmpty) return null;
    return jsonDecode(utf8.decode(respuesta.bodyBytes));
  }

  ApiException _error(http.Response respuesta) {
    String mensaje = 'Ha ocurrido un error. Inténtalo de nuevo.';
    Map<String, String> errores = const {};
    try {
      final json = jsonDecode(utf8.decode(respuesta.bodyBytes));
      if (json is Map) {
        if (json['detail'] is String) mensaje = json['detail'] as String;
        if (json['errores'] is Map) {
          errores = (json['errores'] as Map).map(
            (campo, texto) => MapEntry(campo.toString(), texto.toString()),
          );
        }
      }
    } on FormatException {
      // The body is not JSON (or empty): keep the generic message
    }
    return ApiException(respuesta.statusCode, mensaje, errores: errores);
  }
}
