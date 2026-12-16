import 'package:material_ui/material_ui.dart';

import '../../models/receta.dart';

/// Dietary need label. Always shows the name as text, not only a color (RF-07).
class EtiquetaNecesidad extends StatelessWidget {
  const EtiquetaNecesidad(this.necesidad, {super.key});

  final Necesidad necesidad;

  @override
  Widget build(BuildContext context) {
    final colores = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
      decoration: BoxDecoration(
        color: colores.secondaryContainer,
        borderRadius: BorderRadius.circular(8),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(Icons.check, size: 14, color: colores.onSecondaryContainer),
          const SizedBox(width: 4),
          Text(
            necesidad.nombre,
            style: Theme.of(context).textTheme.labelMedium?.copyWith(color: colores.onSecondaryContainer),
          ),
        ],
      ),
    );
  }
}

/// "15 min · Fácil · Comida": time, difficulty and category of a recipe.
class DatosReceta extends StatelessWidget {
  const DatosReceta(this.receta, {super.key, this.conRaciones = false});

  final RecetaResumen receta;
  final bool conRaciones;

  @override
  Widget build(BuildContext context) {
    final estilo = Theme.of(context).textTheme.bodyMedium;
    final color = Theme.of(context).colorScheme.onSurfaceVariant;
    Widget dato(IconData icono, String texto) => Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icono, size: 18, color: color),
            const SizedBox(width: 4),
            Text(texto, style: estilo?.copyWith(color: color)),
          ],
        );
    return Wrap(
      spacing: 16,
      runSpacing: 4,
      children: [
        dato(Icons.schedule, '${receta.tiempoMinutos} min'),
        if (receta.dificultad != null) dato(Icons.signal_cellular_alt, receta.dificultad!.texto),
        dato(Icons.restaurant_menu, receta.categoria),
        if (conRaciones)
          dato(Icons.people_outline, '${receta.raciones} ${receta.raciones == 1 ? 'ración' : 'raciones'}'),
      ],
    );
  }
}
