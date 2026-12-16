import 'package:flutter_test/flutter_test.dart';
import 'package:glumine/main.dart';
import 'package:glumine/models/sesion.dart';
import 'package:material_ui/material_ui.dart';

import 'fakes.dart';

void main() {
  late BackendFalso backend;
  late MemoriaSesionStorage storage;

  setUp(() {
    backend = BackendFalso();
    storage = MemoriaSesionStorage();
  });

  Future<void> abrirApp(WidgetTester tester) async {
    final auth = backend.controlador(storage);
    await auth.iniciar();
    await tester.pumpWidget(GLumineApp(auth: auth, recetaApi: backend.recetaApi, alimentoApi: backend.alimentoApi));
    await tester.pumpAndSettle();
  }

  Finder campo(String etiqueta) => find.widgetWithText(TextFormField, etiqueta);

  group('Iniciar sesión (CU-02)', () {
    testWidgets('sin sesión guardada se abre el login', (tester) async {
      await abrirApp(tester);

      expect(find.text('Iniciar sesión'), findsOneWidget);
      expect(find.widgetWithText(FilledButton, 'Entrar'), findsOneWidget);
    });

    testWidgets('con los campos vacíos no se envía nada', (tester) async {
      await abrirApp(tester);

      await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
      await tester.pumpAndSettle();

      expect(find.text('Escribe tu correo electrónico'), findsOneWidget);
      expect(find.text('Escribe tu contraseña'), findsOneWidget);
      expect(backend.peticiones, isEmpty);
    });

    testWidgets('con datos correctos entra en Inicio y guarda la sesión', (tester) async {
      await abrirApp(tester);

      await tester.enterText(campo('Correo electrónico'), ' Ana@mail.com ');
      await tester.enterText(campo('Contraseña'), 'contrasena123');
      await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
      await tester.pumpAndSettle();

      expect(find.text('Hola, Ana'), findsOneWidget);
      expect(storage.guardada?.token, 'token-valido');
    });

    testWidgets('con la contraseña incorrecta muestra el mensaje del servidor (4a)', (tester) async {
      await abrirApp(tester);

      await tester.enterText(campo('Correo electrónico'), 'ana@mail.com');
      await tester.enterText(campo('Contraseña'), 'otra-cosa');
      await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
      await tester.pumpAndSettle();

      expect(find.text('El correo o la contraseña no son correctos'), findsOneWidget);
      expect(find.text('Iniciar sesión'), findsOneWidget);
      expect(storage.guardada, isNull);
    });

    testWidgets('sin conexión avisa de que no puede conectar (4b)', (tester) async {
      backend.sinConexion = true;
      await abrirApp(tester);

      await tester.enterText(campo('Correo electrónico'), 'ana@mail.com');
      await tester.enterText(campo('Contraseña'), 'contrasena123');
      await tester.tap(find.widgetWithText(FilledButton, 'Entrar'));
      await tester.pumpAndSettle();

      expect(find.textContaining('No se puede conectar con el servidor'), findsOneWidget);
    });

    testWidgets('el botón del ojo muestra y oculta la contraseña', (tester) async {
      await abrirApp(tester);

      EditableText texto() => tester.widget<EditableText>(
            find.descendant(of: campo('Contraseña'), matching: find.byType(EditableText)));
      expect(texto().obscureText, isTrue);

      await tester.tap(find.byTooltip('Mostrar contraseña'));
      await tester.pump();
      expect(texto().obscureText, isFalse);
    });
  });

  group('Crear cuenta (CU-01)', () {
    Future<void> abrirRegistro(WidgetTester tester) async {
      await abrirApp(tester);
      await tester.tap(find.widgetWithText(TextButton, 'Crear cuenta'));
      await tester.pumpAndSettle();
    }

    testWidgets('comprueba la longitud y que las contraseñas coinciden', (tester) async {
      await abrirRegistro(tester);
      expect(find.text('Al menos 8 caracteres.'), findsOneWidget);

      await tester.enterText(campo('Nombre'), 'Luis');
      await tester.enterText(campo('Correo electrónico'), 'luis@mail.com');
      await tester.enterText(campo('Contraseña'), 'corta');
      await tester.enterText(campo('Repetir contraseña'), 'distinta');
      await tester.tap(find.widgetWithText(FilledButton, 'Crear cuenta'));
      await tester.pumpAndSettle();

      expect(find.text('La contraseña debe tener al menos 8 caracteres'), findsOneWidget);
      // The hint hides while there is an error, so the two texts do not pile up (found on the emulator)
      expect(find.text('Al menos 8 caracteres.'), findsNothing);
      expect(find.text('Las contraseñas no coinciden'), findsOneWidget);
      expect(backend.peticiones, isEmpty);
    });

    testWidgets('con datos correctos crea la cuenta y entra en Inicio', (tester) async {
      await abrirRegistro(tester);

      await tester.enterText(campo('Nombre'), 'Luis');
      await tester.enterText(campo('Correo electrónico'), 'luis@mail.com');
      await tester.enterText(campo('Contraseña'), 'contrasena123');
      await tester.enterText(campo('Repetir contraseña'), 'contrasena123');
      await tester.tap(find.widgetWithText(FilledButton, 'Crear cuenta'));
      await tester.pumpAndSettle();

      expect(find.text('Hola, Luis'), findsOneWidget);
      expect(find.byType(BackButton), findsNothing);
    });

    testWidgets('si el correo ya existe muestra el aviso del servidor', (tester) async {
      await abrirRegistro(tester);

      await tester.enterText(campo('Nombre'), 'Ana');
      await tester.enterText(campo('Correo electrónico'), 'ana@mail.com');
      await tester.enterText(campo('Contraseña'), 'contrasena123');
      await tester.enterText(campo('Repetir contraseña'), 'contrasena123');
      await tester.tap(find.widgetWithText(FilledButton, 'Crear cuenta'));
      await tester.pumpAndSettle();

      expect(find.text('Ya existe una cuenta con ese correo'), findsOneWidget);
    });
  });

  group('Sesión guardada', () {
    testWidgets('al abrir la app con una sesión válida entra directamente', (tester) async {
      storage.guardada = Sesion.fromJson(BackendFalso.respuestaSesion());
      await abrirApp(tester);

      // The name comes updated from GET /api/usuarios/me
      expect(find.text('Hola, Ana actualizada'), findsOneWidget);
    });

    testWidgets('una sesión caducada se borra y se abre el login', (tester) async {
      final json = BackendFalso.respuestaSesion()
        ..['expiraEn'] = DateTime.now().subtract(const Duration(minutes: 1)).toUtc().toIso8601String();
      storage.guardada = Sesion.fromJson(json);
      await abrirApp(tester);

      expect(find.text('Iniciar sesión'), findsOneWidget);
      expect(storage.guardada, isNull);
    });

    testWidgets('sin conexión se mantiene la sesión guardada (RNF-03)', (tester) async {
      backend.sinConexion = true;
      storage.guardada = Sesion.fromJson(BackendFalso.respuestaSesion());
      await abrirApp(tester);

      expect(find.text('Hola, Ana'), findsOneWidget);
    });

    testWidgets('si el servidor rechaza el token se cierra la sesión', (tester) async {
      final json = BackendFalso.respuestaSesion()..['token'] = 'token-revocado';
      storage.guardada = Sesion.fromJson(json);
      await abrirApp(tester);

      expect(find.text('Iniciar sesión'), findsOneWidget);
      expect(storage.guardada, isNull);
    });

    testWidgets('cerrar sesión pide confirmación y vuelve al login (CU-18)', (tester) async {
      storage.guardada = Sesion.fromJson(BackendFalso.respuestaSesion());
      await abrirApp(tester);

      await tester.tap(find.byTooltip('Cerrar sesión'));
      await tester.pumpAndSettle();
      await tester.tap(find.widgetWithText(FilledButton, 'Cerrar sesión'));
      await tester.pumpAndSettle();

      expect(find.text('Iniciar sesión'), findsOneWidget);
      expect(storage.guardada, isNull);
    });
  });
}
