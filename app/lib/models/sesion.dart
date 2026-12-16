import 'usuario.dart';

/// Logged-in session: the token the backend gave and the user it belongs to.
class Sesion {
  const Sesion({
    required this.token,
    required this.expiraEn,
    required this.usuario,
  });

  final String token;
  final DateTime expiraEn;
  final Usuario usuario;

  bool estaCaducada([DateTime? ahora]) =>
      !(ahora ?? DateTime.now()).isBefore(expiraEn);

  Sesion conUsuario(Usuario usuario) =>
      Sesion(token: token, expiraEn: expiraEn, usuario: usuario);

  factory Sesion.fromJson(Map<String, dynamic> json) => Sesion(
        token: json['token'] as String,
        expiraEn: DateTime.parse(json['expiraEn'] as String),
        usuario: Usuario.fromJson(json['usuario'] as Map<String, dynamic>),
      );

  Map<String, dynamic> toJson() => {
        'token': token,
        'expiraEn': expiraEn.toIso8601String(),
        'usuario': usuario.toJson(),
      };
}
