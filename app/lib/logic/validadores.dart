/// Checks of the forms. They match the rules of the backend (RegistroRequest),
/// so most errors are shown before sending anything.
library;

final _formatoEmail = RegExp(r'^[^@\s]+@[^@\s]+\.[^@\s]+$');

String? validarEmail(String? valor) {
  final texto = valor?.trim() ?? '';
  if (texto.isEmpty) return 'Escribe tu correo electrónico';
  if (texto.length > 255 || !_formatoEmail.hasMatch(texto)) {
    return 'El correo no es válido';
  }
  return null;
}

/// For the login form: only checks that there is something written.
String? validarPasswordLogin(String? valor) =>
    (valor ?? '').isEmpty ? 'Escribe tu contraseña' : null;

/// For the register form. BCrypt only uses the first 72 bytes of a password.
String? validarPasswordNueva(String? valor) {
  final texto = valor ?? '';
  if (texto.isEmpty) return 'Escribe una contraseña';
  if (texto.length < 8) return 'La contraseña debe tener al menos 8 caracteres';
  if (texto.length > 72) return 'La contraseña no puede tener más de 72 caracteres';
  return null;
}

String? validarNombre(String? valor) {
  final texto = valor?.trim() ?? '';
  if (texto.isEmpty) return 'Escribe tu nombre';
  if (texto.length > 100) return 'El nombre no puede tener más de 100 caracteres';
  return null;
}
