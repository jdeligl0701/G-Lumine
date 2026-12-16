import 'package:material_ui/material_ui.dart';

/// Credit to Open Food Facts, required by its licence (ODbL), and a reminder that the data may have mistakes.
class AvisoFuente extends StatelessWidget {
  const AvisoFuente({super.key});

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Text(
      'Datos de Open Food Facts (openfoodfacts.org), con licencia ODbL. '
      'Es una base de datos colaborativa y puede tener errores: comprueba siempre la etiqueta del envase.',
      textAlign: TextAlign.center,
      style: tema.textTheme.bodySmall?.copyWith(color: tema.colorScheme.onSurfaceVariant),
    );
  }
}
