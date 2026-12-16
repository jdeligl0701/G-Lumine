import 'package:flutter_test/flutter_test.dart';
import 'package:glumine/main.dart';
import 'package:glumine/models/alimento.dart';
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

  /// Opens the app with a session started and goes to Alimentos.
  Future<void> abrirAlimentos(WidgetTester tester) async {
    final auth = backend.controlador(storage);
    await auth.iniciar();
    await tester.pumpWidget(GLumineApp(auth: auth, recetaApi: backend.recetaApi, alimentoApi: backend.alimentoApi));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Alimentos'));
    await tester.pumpAndSettle();
  }

  Future<void> escribir(WidgetTester tester, String texto) async {
    await tester.enterText(find.widgetWithText(TextField, 'Buscar alimentos'), texto);
    await tester.pump(const Duration(milliseconds: 500));
    await tester.pumpAndSettle();
  }

  Finder tarjeta(String nombre) => find.widgetWithText(Card, nombre);

  /// The list of results (the chips are also a list, but horizontal).
  final listaVertical = find.byWidgetPredicate((w) => w is Scrollable && w.axisDirection == AxisDirection.down);

  /// Scrolls until the widget is visible and taps it, as a person would on a small screen.
  Future<void> pulsar(WidgetTester tester, Finder finder) async {
    await tester.ensureVisible(finder);
    await tester.pumpAndSettle();
    await tester.tap(finder);
    await tester.pumpAndSettle();
  }

  group('Buscador de alimentos (CU-12, CU-14)', () {
    testWidgets('muestra los alimentos con sus hidratos y sus etiquetas en texto', (tester) async {
      await abrirAlimentos(tester);

      expect(find.text('3 alimentos'), findsOneWidget);
      final pan = tarjeta('Pan sin gluten');
      expect(find.descendant(of: pan, matching: find.text('Schär · Panes sin gluten')), findsOneWidget);
      expect(find.descendant(of: pan, matching: find.text('Hidratos de carbono: 50 g por 100 g')), findsOneWidget);
      expect(find.descendant(of: pan, matching: find.text('Sin gluten (celiaquía)')), findsOneWidget);
      // Drinks are per 100 ml, with Spanish decimals
      expect(find.text('Hidratos de carbono: 4,6 g por 100 ml'), findsOneWidget);
      // ODbL licence: the source is credited at the end of the list
      await tester.scrollUntilVisible(find.textContaining('Datos de Open Food Facts'), 200,
          scrollable: listaVertical);
      expect(find.textContaining('Datos de Open Food Facts'), findsOneWidget);
    });

    testWidgets('no ofrece el filtro "Diabetes", porque los alimentos no llevan esa etiqueta', (tester) async {
      await abrirAlimentos(tester);

      expect(find.widgetWithText(FilterChip, 'Sin lactosa'), findsOneWidget);
      expect(find.widgetWithText(FilterChip, 'Diabetes'), findsNothing);
    });

    testWidgets('busca por nombre o marca y combina las necesidades', (tester) async {
      await abrirAlimentos(tester);

      await escribir(tester, 'leche');
      expect(find.text('1 alimento'), findsOneWidget);
      expect(tarjeta('Leche entera sin lactosa'), findsOneWidget);
      expect(backend.busquedasAlimentos.last.queryParameters['q'], 'leche');

      await escribir(tester, '');
      await pulsar(tester, find.widgetWithText(FilterChip, 'Sin lactosa'));
      await pulsar(tester, find.widgetWithText(FilterChip, 'Vegana'));

      expect(backend.busquedasAlimentos.last.queryParametersAll['necesidad'], ['SIN_LACTOSA', 'VEGANA']);
      expect(tarjeta('Bebida de avena'), findsOneWidget);
      expect(tarjeta('Leche entera sin lactosa'), findsNothing);
    });

    testWidgets('sin resultados avisa y "Quitar filtros" vuelve a la lista completa', (tester) async {
      await abrirAlimentos(tester);

      await escribir(tester, 'chorizo');
      expect(find.textContaining('No hay alimentos que cumplan'), findsOneWidget);

      await tester.tap(find.text('Quitar filtros'));
      await tester.pumpAndSettle();
      expect(find.text('3 alimentos'), findsOneWidget);
      expect(find.widgetWithText(TextField, 'chorizo'), findsNothing);
    });

    testWidgets('sin nada buscado todavía invita a escribir', (tester) async {
      backend.alimentos.clear();
      await abrirAlimentos(tester);

      expect(find.textContaining('Escribe el nombre de un alimento'), findsOneWidget);
      expect(find.text('Quitar filtros'), findsNothing);
    });

    testWidgets('si Open Food Facts no responde, lo dice y deja reintentar', (tester) async {
      backend.openFoodFactsCaido = true;
      await abrirAlimentos(tester);

      expect(find.textContaining('No se ha podido consultar Open Food Facts'), findsOneWidget);

      backend.openFoodFactsCaido = false;
      await tester.tap(find.text('Reintentar'));
      await tester.pumpAndSettle();
      expect(find.text('3 alimentos'), findsOneWidget);
    });
  });

  group('Ficha del alimento (RF-05)', () {
    testWidgets('muestra la información nutricional, los ingredientes y la fuente', (tester) async {
      await abrirAlimentos(tester);

      await tester.tap(tarjeta('Pan sin gluten'));
      await tester.pumpAndSettle();

      expect(find.text('Información nutricional'), findsOneWidget);
      expect(find.text('Por 100 g'), findsOneWidget);
      expect(find.bySemanticsLabel('Hidratos de carbono: 50 g'), findsOneWidget);
      expect(find.bySemanticsLabel('de los cuales azúcares: 2,5 g'), findsOneWidget);
      expect(find.bySemanticsLabel('Energía: 245 kcal'), findsOneWidget);
      await tester.scrollUntilVisible(find.textContaining('Código de barras'), 200);
      expect(find.text('Almidón de maíz, agua, harina de arroz.'), findsOneWidget);
      expect(
        find.text('Datos de Open Food Facts, actualizados el 16/12/2026. Código de barras: 8410000000010.'),
        findsOneWidget,
      );
    });

    testWidgets('los datos que faltan se dicen, no se dejan en blanco', (tester) async {
      await abrirAlimentos(tester);

      await tester.tap(tarjeta('Bebida de avena'));
      await tester.pumpAndSettle();

      expect(find.text('Vegana'), findsOneWidget);
      expect(find.text('Por 100 ml'), findsOneWidget);
      expect(find.bySemanticsLabel('Sal: Sin dato'), findsOneWidget);
      await tester.scrollUntilVisible(find.text('Open Food Facts no tiene la lista de ingredientes de este producto.'), 200);
      expect(find.text('Open Food Facts no tiene la lista de ingredientes de este producto.'), findsOneWidget);
    });
  });

  test('los números se muestran en formato español', () {
    expect(numeroEnEspanol(34.9), '34,9');
    expect(numeroEnEspanol(4), '4');
    expect(numeroEnEspanol(100), '100');
    expect(numeroEnEspanol(0.08), '0,08');
    expect(numeroEnEspanol(0), '0');
    expect(numeroEnEspanol(1.234), '1,23'); // Two decimals at most
  });
}
