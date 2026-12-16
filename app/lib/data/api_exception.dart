/// Error answered by the backend, with a message in Spanish that can be shown
/// as it is (see "Errores" in docs/api.md).
class ApiException implements Exception {
  const ApiException(this.status, this.mensaje, {this.errores = const {}});

  /// HTTP status code: 400, 401, 409...
  final int status;
  final String mensaje;

  /// Message of each wrong field, for validation errors (400).
  final Map<String, String> errores;

  @override
  String toString() => 'ApiException($status): $mensaje';
}

/// The backend could not be reached: no Internet, server off or too slow (CU-02, 4b).
class SinConexionException extends ApiException {
  const SinConexionException()
      : super(
          0,
          'No se puede conectar con el servidor. '
          'Comprueba tu conexión a Internet e inténtalo de nuevo.',
        );
}
