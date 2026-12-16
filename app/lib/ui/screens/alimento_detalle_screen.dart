import 'package:material_ui/material_ui.dart';

import '../../data/alimento_api.dart';
import '../../data/api_exception.dart';
import '../../logic/auth_controller.dart';
import '../../models/alimento.dart';
import '../widgets/aviso_fuente.dart';
import '../widgets/etiqueta_necesidad.dart';

/// Food card: category, labels, nutritional values, ingredients and source (CU-12, RF-05).
class AlimentoDetalleScreen extends StatefulWidget {
  const AlimentoDetalleScreen({
    super.key,
    required this.api,
    required this.auth,
    required this.resumen,
  });

  final AlimentoApi api;
  final AuthController auth;

  /// Data already known from the list: shown at once while the rest loads.
  final AlimentoResumen resumen;

  @override
  State<AlimentoDetalleScreen> createState() => _AlimentoDetalleScreenState();
}

class _AlimentoDetalleScreenState extends State<AlimentoDetalleScreen> {
  AlimentoDetalle? _alimento;
  String? _error;

  @override
  void initState() {
    super.initState();
    _cargar();
  }

  Future<void> _cargar() async {
    final token = widget.auth.sesion?.token;
    if (token == null) return;
    setState(() => _error = null);
    try {
      final alimento = await widget.api.obtener(token, widget.resumen.id);
      if (mounted) setState(() => _alimento = alimento);
    } on ApiException catch (e) {
      if (e.status == 401) {
        await widget.auth.cerrarSesion();
        return;
      }
      if (mounted) setState(() => _error = e.mensaje);
    }
  }

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final resumen = _alimento?.resumen ?? widget.resumen;
    final secundario = tema.textTheme.bodyLarge?.copyWith(color: tema.colorScheme.onSurfaceVariant);

    Widget seccion(String titulo) => Padding(
          padding: const EdgeInsets.only(top: 24, bottom: 8),
          child: Semantics(header: true, child: Text(titulo, style: tema.textTheme.titleLarge)),
        );

    return Scaffold(
      appBar: AppBar(title: const Text('Alimento')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 32),
        children: [
          Semantics(header: true, child: Text(resumen.nombre, style: tema.textTheme.headlineSmall)),
          if (resumen.marca != null) ...[
            const SizedBox(height: 4),
            Text(resumen.marca!, style: secundario),
          ],
          if (resumen.categoria != null) ...[
            const SizedBox(height: 8),
            Row(
              children: [
                Icon(Icons.category_outlined, size: 18, color: tema.colorScheme.onSurfaceVariant),
                const SizedBox(width: 4),
                Expanded(child: Text(resumen.categoria!, style: secundario)),
              ],
            ),
          ],
          if (resumen.necesidades.isNotEmpty) ...[
            const SizedBox(height: 12),
            Wrap(
              spacing: 6,
              runSpacing: 6,
              children: [for (final n in resumen.necesidades) EtiquetaNecesidad(n)],
            ),
          ],
          if (_alimento case final alimento?) ...[
            seccion('Información nutricional'),
            _TablaNutrientes(alimento.nutrientes),
            seccion('Ingredientes'),
            Text(
              alimento.ingredientes ?? 'Open Food Facts no tiene la lista de ingredientes de este producto.',
              style: alimento.ingredientes == null ? secundario : tema.textTheme.bodyLarge,
            ),
            seccion('Fuente'),
            Text(_textoFuente(alimento), style: tema.textTheme.bodyLarge),
            const SizedBox(height: 16),
            const AvisoFuente(),
          ] else if (_error != null) ...[
            const SizedBox(height: 32),
            Text(_error!, textAlign: TextAlign.center),
            const SizedBox(height: 16),
            Center(child: OutlinedButton(onPressed: _cargar, child: const Text('Reintentar'))),
          ] else
            const Padding(
              padding: EdgeInsets.all(32),
              child: Center(child: CircularProgressIndicator(semanticsLabel: 'Cargando el alimento')),
            ),
        ],
      ),
    );
  }

  /// "Datos de Open Food Facts, actualizados el 16/12/2026. Código de barras: 8410297115448."
  static String _textoFuente(AlimentoDetalle alimento) {
    final partes = <String>['Datos de ${alimento.fuente}'];
    if (alimento.actualizadoEn case final fecha?) {
      String dos(int n) => n.toString().padLeft(2, '0');
      partes[0] += ', actualizados el ${dos(fecha.day)}/${dos(fecha.month)}/${fecha.year}';
    }
    if (alimento.codigoOff case final codigo?) partes.add('Código de barras: $codigo');
    return '${partes.join('. ')}.';
  }
}

/// Nutritional values per 100 g (or 100 ml). Carbohydrates go first and in bold: they are what counts for insulin.
class _TablaNutrientes extends StatelessWidget {
  const _TablaNutrientes(this.nutrientes);

  final Nutrientes nutrientes;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final base = nutrientes.por100ml ? '100 ml' : '100 g';

    Widget fila(String nombre, double? valor, String unidad, {bool destacado = false, bool sangria = false}) {
      final texto = valor == null ? 'Sin dato' : '${numeroEnEspanol(valor)} $unidad';
      final estilo = destacado
          ? tema.textTheme.bodyLarge?.copyWith(fontWeight: FontWeight.bold)
          : tema.textTheme.bodyLarge;
      // container: each row is read on its own by the screen reader
      return Semantics(
        container: true,
        label: '$nombre: $texto',
        excludeSemantics: true,
        child: Container(
          padding: EdgeInsets.fromLTRB(sangria ? 16 : 0, 8, 0, 8),
          decoration: BoxDecoration(border: Border(bottom: BorderSide(color: tema.dividerColor))),
          child: Row(
            children: [
              Expanded(child: Text(nombre, style: estilo)),
              Text(texto, style: valor == null ? estilo?.copyWith(color: tema.colorScheme.onSurfaceVariant) : estilo),
            ],
          ),
        ),
      );
    }

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Text('Por $base', style: tema.textTheme.bodyMedium?.copyWith(color: tema.colorScheme.onSurfaceVariant)),
        fila('Hidratos de carbono', nutrientes.hidratos, 'g', destacado: true),
        fila('de los cuales azúcares', nutrientes.azucares, 'g', sangria: true),
        fila('Energía', nutrientes.kcal, 'kcal'),
        fila('Grasas', nutrientes.grasas, 'g'),
        fila('Proteínas', nutrientes.proteinas, 'g'),
        fila('Fibra', nutrientes.fibra, 'g'),
        fila('Sal', nutrientes.sal, 'g'),
      ],
    );
  }
}
