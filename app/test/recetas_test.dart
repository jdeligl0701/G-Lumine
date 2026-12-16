import 'package:flutter_test/flutter_test.dart';
import 'package:glumine/main.dart';
import 'package:glumine/models/receta.dart';
import 'package:glumine/models/sesion.dart';
import 'package:material_ui/material_ui.dart';

import 'fakes.dart';

void main() {
  late BackendFalso backend;
  late MemoriaSesionStorage storage;

  setUp(() {
    backend = BackendFalso();
    storage = MemoriaSesionStorage()..guardada = Sesion.fromJson(BackendFalso.respuestaSesion());
  });

  /// Opens the app with a session started and goes to Recetas.
  Future<void> abrirRecetas(WidgetTester tester) async {
    final auth = backend.controlador(storage);
    await auth.iniciar();
    await tester.pumpWidget(GLumineApp(auth: auth, recetaApi: backend.recetaApi, alimentoApi: backend.alimentoApi));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Recetas'));
    await tester.pumpAndSettle();
  }

  Finder tarjeta(String titulo) => find.widgetWithText(Card, titulo);

  /// Scrolls until the widget is visible and taps it, as a person would on a small screen.
  Future<void> pulsar(WidgetTester tester, Finder finder) async {
    await tester.ensureVisible(finder);
    await tester.pumpAndSettle();
    await tester.tap(finder);
  }

  group('Catálogo (CU-13)', () {
    testWidgets('muestra las recetas con sus etiquetas en texto', (tester) async {
      await abrirRecetas(tester);

      expect(find.text('3 recetas'), findsOneWidget);
      expect(tarjeta('Ensalada de garbanzos'), findsOneWidget);
      expect(tarjeta('Lentejas estofadas'), findsOneWidget);
      // RF-07: the labels are text, inside the card
      expect(find.descendant(of: tarjeta('Ensalada de garbanzos'), matching: find.text('Vegana')), findsOneWidget);
      expect(find.descendant(of: tarjeta('Ensalada de garbanzos'), matching: find.text('15 min')), findsOneWidget);
      expect(find.descendant(of: tarjeta('Ensalada de garbanzos'), matching: find.text('Fácil')), findsOneWidget);
    });

    testWidgets('todas las tarjetas ocupan el mismo ancho, sea cual sea su título', (tester) async {
      await abrirRecetas(tester);

      // Found on the emulator: short titles made narrower cards
      final anchos = {
        for (final titulo in ['Ensalada de garbanzos', 'Lentejas estofadas', 'Tortilla de calabacín'])
          tester.getSize(tarjeta(titulo)).width,
      };
      expect(anchos, hasLength(1));
    });

    testWidgets('al pulsar una receta se ve el detalle con ingredientes y pasos', (tester) async {
      await abrirRecetas(tester);

      await tester.tap(tarjeta('Ensalada de garbanzos'));
      await tester.pumpAndSettle();

      expect(find.text('Ensalada fresca de legumbres.'), findsOneWidget);
      expect(find.text('2 raciones'), findsOneWidget);
      expect(find.text('Ingredientes'), findsOneWidget);
      expect(find.text('Garbanzos cocidos'), findsOneWidget);
      expect(find.text('400 g'), findsOneWidget);
      expect(find.text('0,5 unidad'), findsOneWidget);
      expect(find.text('Sal'), findsOneWidget);
      expect(find.text('Pasos'), findsOneWidget);
      expect(find.bySemanticsLabel('Paso 1. Escurre los garbanzos.'), findsOneWidget);
      expect(find.bySemanticsLabel('Paso 2. Mezcla y aliña.'), findsOneWidget);
    });
  });

  group('Buscar y filtrar (CU-14)', () {
    testWidgets('buscar por nombre espera a que se deje de escribir', (tester) async {
      await abrirRecetas(tester);
      final antes = backend.busquedas.length;

      await tester.enterText(find.widgetWithText(TextField, 'Buscar recetas'), 'lent');
      await tester.pump(const Duration(milliseconds: 100));
      expect(backend.busquedas.length, antes, reason: 'todavía no ha buscado');

      await tester.pumpAndSettle(const Duration(milliseconds: 500));
      expect(backend.busquedas.last.queryParameters['q'], 'lent');
      expect(find.text('1 receta'), findsOneWidget);
      expect(tarjeta('Lentejas estofadas'), findsOneWidget);
      expect(tarjeta('Ensalada de garbanzos'), findsNothing);
    });

    testWidgets('varias necesidades se combinan: solo salen las que tienen todas', (tester) async {
      await abrirRecetas(tester);

      await pulsar(tester, find.widgetWithText(FilterChip, 'Vegana'));
      await tester.pumpAndSettle();
      expect(find.text('2 recetas'), findsOneWidget);

      await pulsar(tester, find.widgetWithText(FilterChip, 'Diabetes'));
      await tester.pumpAndSettle();

      expect(backend.busquedas.last.queryParametersAll['necesidad'], containsAll(['VEGANA', 'DIABETES']));
      expect(find.text('1 receta'), findsOneWidget);
      expect(tarjeta('Lentejas estofadas'), findsOneWidget);
    });

    testWidgets('los filtros de la hoja se aplican y se cuentan en el botón', (tester) async {
      await abrirRecetas(tester);

      await tester.tap(find.byTooltip('Filtros'));
      await tester.pumpAndSettle();
      await pulsar(tester, find.widgetWithText(ChoiceChip, 'Media'));
      await pulsar(tester, find.widgetWithText(ChoiceChip, 'Hasta 30 min'));
      await tester.pump();
      await pulsar(tester, find.widgetWithText(FilledButton, 'Aplicar'));
      await tester.pumpAndSettle();

      final url = backend.busquedas.last;
      expect(url.queryParameters['dificultad'], 'MEDIA');
      expect(url.queryParameters['tiempoMax'], '30');
      expect(find.text('1 receta'), findsOneWidget);
      expect(tarjeta('Tortilla de calabacín'), findsOneWidget);
      expect(find.byTooltip('Filtros (2 en uso)'), findsOneWidget);
      // A screen reader says the whole name, not only the "2" of the badge (found on the emulator)
      final boton = tester.getSemantics(find.byTooltip('Filtros (2 en uso)'));
      expect(boton.tooltip, 'Filtros (2 en uso)');
      expect(boton.label, isEmpty);
    });

    testWidgets('sin resultados avisa y "Quitar filtros" vuelve al catálogo completo', (tester) async {
      await abrirRecetas(tester);

      await tester.enterText(find.widgetWithText(TextField, 'Buscar recetas'), 'pizza');
      await tester.pumpAndSettle(const Duration(milliseconds: 500));

      expect(find.text('No hay recetas que cumplan todos los filtros. Prueba a quitar alguno.'), findsOneWidget);

      await tester.tap(find.widgetWithText(OutlinedButton, 'Quitar filtros'));
      await tester.pumpAndSettle();

      expect(find.text('3 recetas'), findsOneWidget);
      expect(find.text('pizza'), findsNothing);
    });

    testWidgets('carga la siguiente página al llegar al final de la lista', (tester) async {
      for (var i = 0; i < 25; i++) {
        backend.recetas.add({
          ...backend.recetas.first,
          'id': 100 + i,
          'titulo': 'Receta extra ${i.toString().padLeft(2, '0')}',
        });
      }
      await abrirRecetas(tester);
      expect(find.text('28 recetas'), findsOneWidget);
      expect(backend.busquedas.last.queryParameters['pagina'], '0');

      await tester.drag(find.byType(ListView), const Offset(0, -20000));
      await tester.pumpAndSettle();

      expect(backend.busquedas.last.queryParameters['pagina'], '1');
      await tester.drag(find.byType(ListView), const Offset(0, -20000));
      await tester.pumpAndSettle();
      expect(tarjeta('Receta extra 24'), findsOneWidget);
    });
  });

  group('Errores', () {
    testWidgets('sin conexión muestra el aviso y "Reintentar" vuelve a buscar', (tester) async {
      final auth = backend.controlador(storage);
      await auth.iniciar();
      await tester.pumpWidget(GLumineApp(auth: auth, recetaApi: backend.recetaApi, alimentoApi: backend.alimentoApi));
      await tester.pumpAndSettle();
      backend.sinConexion = true;
      await tester.tap(find.text('Recetas'));
      await tester.pumpAndSettle();

      expect(find.textContaining('No se puede conectar con el servidor'), findsOneWidget);

      expect(find.byType(FilterChip), findsNothing);

      backend.sinConexion = false;
      await tester.tap(find.widgetWithText(OutlinedButton, 'Reintentar'));
      await tester.pumpAndSettle();

      expect(find.text('3 recetas'), findsOneWidget);
      // The need chips come back too, not only the recipes (found on the emulator)
      expect(find.widgetWithText(FilterChip, 'Diabetes'), findsOneWidget);
    });

    testWidgets('si el token caduca, vuelve al login sin dejar pantallas abiertas', (tester) async {
      await abrirRecetas(tester);

      backend.tokenRechazado = true;
      await pulsar(tester, find.widgetWithText(FilterChip, 'Vegana'));
      await tester.pumpAndSettle();

      expect(find.text('Iniciar sesión'), findsOneWidget);
      expect(find.text('Recetas'), findsNothing);
      expect(storage.guardada, isNull);
    });
  });

  test('las cantidades se muestran en formato español', () {
    expect(const Ingrediente(nombre: 'Garbanzos', cantidad: 400, unidad: 'g').cantidadTexto, '400 g');
    expect(const Ingrediente(nombre: 'Cebolla', cantidad: 0.5, unidad: 'unidad').cantidadTexto, '0,5 unidad');
    expect(const Ingrediente(nombre: 'Huevos', cantidad: 4).cantidadTexto, '4');
    expect(const Ingrediente(nombre: 'Sal').cantidadTexto, '');
  });
}
