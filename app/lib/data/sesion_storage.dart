import 'dart:convert';

import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import '../models/sesion.dart';

/// Keeps the session on the phone so the user does not log in every time.
abstract class SesionStorage {
  Future<Sesion?> leer();
  Future<void> guardar(Sesion sesion);
  Future<void> borrar();
}

/// Saves the session encrypted (Android Keystore / iOS Keychain), as RNF-02 asks.
class SecureSesionStorage implements SesionStorage {
  SecureSesionStorage([FlutterSecureStorage? storage])
      : _storage = storage ?? const FlutterSecureStorage();

  static const _clave = 'sesion';
  final FlutterSecureStorage _storage;

  @override
  Future<Sesion?> leer() async {
    final texto = await _storage.read(key: _clave);
    if (texto == null) return null;
    try {
      return Sesion.fromJson(jsonDecode(texto) as Map<String, dynamic>);
    } on Object {
      // Saved by an older version or damaged: start again without a session
      await borrar();
      return null;
    }
  }

  @override
  Future<void> guardar(Sesion sesion) =>
      _storage.write(key: _clave, value: jsonEncode(sesion.toJson()));

  @override
  Future<void> borrar() => _storage.delete(key: _clave);
}
