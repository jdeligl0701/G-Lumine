import 'package:material_ui/material_ui.dart';

/// Message in the middle of the screen: no results or an error, with an optional button.
class AvisoCentrado extends StatelessWidget {
  const AvisoCentrado({
    super.key,
    required this.icono,
    required this.texto,
    this.boton,
    this.alPulsar,
    this.esError = false,
  });

  final IconData icono;
  final String texto;
  final String? boton;
  final VoidCallback? alPulsar;
  final bool esError;

  @override
  Widget build(BuildContext context) {
    final colores = Theme.of(context).colorScheme;
    return Center(
      child: SingleChildScrollView(
        padding: const EdgeInsets.all(32),
        child: Semantics(
          liveRegion: true,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(icono, size: 48, color: esError ? colores.error : colores.onSurfaceVariant),
              const SizedBox(height: 16),
              Text(texto, textAlign: TextAlign.center, style: Theme.of(context).textTheme.bodyLarge),
              if (boton != null) ...[
                const SizedBox(height: 16),
                OutlinedButton(onPressed: alPulsar, child: Text(boton!)),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
