import 'package:material_ui/material_ui.dart';

/// Name and slogan of the app, at the top of the login and register screens.
class CabeceraGLumine extends StatelessWidget {
  const CabeceraGLumine({super.key, required this.titulo});

  final String titulo;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'G-Lumine',
          style: tema.textTheme.headlineMedium?.copyWith(
            color: tema.colorScheme.primary,
            fontWeight: FontWeight.bold,
          ),
        ),
        Text('Tu bienestar, en una app', style: tema.textTheme.bodyMedium),
        const SizedBox(height: 32),
        Semantics(
          header: true,
          child: Text(titulo, style: tema.textTheme.headlineSmall),
        ),
      ],
    );
  }
}
