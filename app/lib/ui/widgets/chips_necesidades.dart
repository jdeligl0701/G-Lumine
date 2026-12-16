import 'package:material_ui/material_ui.dart';

import '../../models/receta.dart' show Necesidad;

/// Row of chips to filter by dietary need (RF-08). Several can be chosen: they are combined with AND.
class ChipsNecesidades extends StatelessWidget {
  const ChipsNecesidades({
    super.key,
    required this.necesidades,
    required this.seleccion,
    required this.alPulsar,
  });

  final List<Necesidad> necesidades;

  /// Codes chosen.
  final Set<String> seleccion;
  final ValueChanged<String> alPulsar;

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      padding: const EdgeInsets.symmetric(horizontal: 16),
      child: Row(
        children: [
          for (final necesidad in necesidades)
            Padding(
              padding: const EdgeInsets.only(right: 8),
              child: FilterChip(
                label: Text(necesidad.nombre),
                selected: seleccion.contains(necesidad.codigo),
                onSelected: (_) => alPulsar(necesidad.codigo),
              ),
            ),
        ],
      ),
    );
  }
}
