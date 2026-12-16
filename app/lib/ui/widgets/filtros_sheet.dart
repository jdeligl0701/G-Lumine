import 'package:material_ui/material_ui.dart';

import '../../data/receta_api.dart';
import '../../models/receta.dart';

/// Sheet with the filters that do not fit as chips: category, difficulty, time and ingredient (RF-08).
/// Returns the chosen filters, or null if it is closed without applying.
Future<FiltrosReceta?> mostrarFiltros(BuildContext context, FiltrosReceta actuales) {
  return showModalBottomSheet<FiltrosReceta>(
    context: context,
    isScrollControlled: true,
    showDragHandle: true,
    builder: (_) => _FiltrosSheet(actuales),
  );
}

/// Categories of the example recipes. To be loaded from the backend if more are added.
const categorias = ['Desayuno', 'Comida', 'Merienda', 'Cena'];

/// Time limits offered, in minutes.
const tiemposMaximos = [15, 30, 60];

class _FiltrosSheet extends StatefulWidget {
  const _FiltrosSheet(this.actuales);

  final FiltrosReceta actuales;

  @override
  State<_FiltrosSheet> createState() => _FiltrosSheetState();
}

class _FiltrosSheetState extends State<_FiltrosSheet> {
  late FiltrosReceta _filtros = widget.actuales;
  late final _ingrediente = TextEditingController(text: widget.actuales.ingrediente);

  @override
  void dispose() {
    _ingrediente.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    Widget titulo(String texto) => Padding(
          padding: const EdgeInsets.only(top: 16, bottom: 8),
          child: Semantics(header: true, child: Text(texto, style: tema.textTheme.titleMedium)),
        );

    return Padding(
      // Leaves room for the keyboard when writing the ingredient
      padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(24, 0, 24, 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text('Filtros', style: tema.textTheme.titleLarge),
            titulo('Categoría'),
            _Opciones<String?>(
              opciones: [null, ...categorias],
              seleccionada: _filtros.categoria,
              texto: (c) => c ?? 'Todas',
              alElegir: (c) => setState(() => _filtros = _filtros.copiarCon(categoria: () => c)),
            ),
            titulo('Dificultad'),
            _Opciones<Dificultad?>(
              opciones: [null, ...Dificultad.values],
              seleccionada: _filtros.dificultad,
              texto: (d) => d?.texto ?? 'Cualquiera',
              alElegir: (d) => setState(() => _filtros = _filtros.copiarCon(dificultad: () => d)),
            ),
            titulo('Tiempo de preparación'),
            _Opciones<int?>(
              opciones: [null, ...tiemposMaximos],
              seleccionada: _filtros.tiempoMaximo,
              texto: (t) => t == null ? 'Sin límite' : 'Hasta $t min',
              alElegir: (t) => setState(() => _filtros = _filtros.copiarCon(tiempoMaximo: () => t)),
            ),
            titulo('Ingrediente'),
            TextField(
              controller: _ingrediente,
              textInputAction: TextInputAction.done,
              decoration: const InputDecoration(
                labelText: 'Contiene el ingrediente',
                hintText: 'Por ejemplo, garbanzos',
                prefixIcon: Icon(Icons.egg_outlined),
              ),
            ),
            const SizedBox(height: 24),
            Row(
              children: [
                Expanded(
                  child: OutlinedButton(
                    style: OutlinedButton.styleFrom(minimumSize: const Size.fromHeight(52)),
                    onPressed: () => Navigator.of(context).pop(const FiltrosReceta()),
                    child: const Text('Limpiar'),
                  ),
                ),
                const SizedBox(width: 16),
                Expanded(
                  child: FilledButton(
                    onPressed: () => Navigator.of(context).pop(_filtros.copiarCon(ingrediente: _ingrediente.text)),
                    child: const Text('Aplicar'),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

/// Group of chips where only one can be chosen.
class _Opciones<T> extends StatelessWidget {
  const _Opciones({
    required this.opciones,
    required this.seleccionada,
    required this.texto,
    required this.alElegir,
  });

  final List<T> opciones;
  final T seleccionada;
  final String Function(T) texto;
  final ValueChanged<T> alElegir;

  @override
  Widget build(BuildContext context) {
    return Wrap(
      spacing: 8,
      runSpacing: 8,
      children: [
        for (final opcion in opciones)
          ChoiceChip(
            label: Text(texto(opcion)),
            selected: opcion == seleccionada,
            onSelected: (_) => alElegir(opcion),
          ),
      ],
    );
  }
}
