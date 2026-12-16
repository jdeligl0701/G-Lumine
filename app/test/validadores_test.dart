import 'package:flutter_test/flutter_test.dart';
import 'package:glumine/logic/validadores.dart';

void main() {
  test('correo', () {
    expect(validarEmail(''), 'Escribe tu correo electrónico');
    expect(validarEmail('ana'), 'El correo no es válido');
    expect(validarEmail('ana@mail'), 'El correo no es válido');
    expect(validarEmail(' ana@mail.com '), isNull);
  });

  test('contraseña nueva: entre 8 y 72 caracteres, como el backend', () {
    expect(validarPasswordNueva(''), isNotNull);
    expect(validarPasswordNueva('1234567'), isNotNull);
    expect(validarPasswordNueva('12345678'), isNull);
    expect(validarPasswordNueva('a' * 72), isNull);
    expect(validarPasswordNueva('a' * 73), isNotNull);
  });

  test('nombre', () {
    expect(validarNombre('   '), 'Escribe tu nombre');
    expect(validarNombre('a' * 101), isNotNull);
    expect(validarNombre('Ana'), isNull);
  });
}
