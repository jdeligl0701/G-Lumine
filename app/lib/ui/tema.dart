import 'package:material_ui/material_ui.dart';

/// Colors of G-Lumine (the same green and gold as the project documents).
class ColoresGLumine {
  static const verde = Color(0xFF1C4532);
  static const dorado = Color(0xFFE0B040);
}

ThemeData temaGLumine() {
  final colores = ColorScheme.fromSeed(
    seedColor: ColoresGLumine.verde,
    primary: ColoresGLumine.verde,
  );
  return ThemeData(
    colorScheme: colores,
    inputDecorationTheme: const InputDecorationTheme(
      border: OutlineInputBorder(),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        // At least 48 px high: easy to tap (RNF-06)
        minimumSize: const Size.fromHeight(52),
        textStyle: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600),
      ),
    ),
  );
}
