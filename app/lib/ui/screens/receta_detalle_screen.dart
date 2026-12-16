import 'package:material_ui/material_ui.dart';

import '../../data/api_exception.dart';
import '../../data/receta_api.dart';
import '../../logic/auth_controller.dart';
import '../../models/receta.dart';
import '../widgets/etiqueta_necesidad.dart';

/// Full recipe: data, labels, ingredients and steps in order (CU-13, RF-06).
class RecetaDetalleScreen extends StatefulWidget {
  const RecetaDetalleScreen({
    super.key,
    required this.api,
    required this.auth,
    required this.resumen,
  });

  final RecetaApi api;
  final AuthController auth;

  /// Data already known from the list: shown at once while the rest loads.
  final RecetaResumen resumen;

  @override
  State<RecetaDetalleScreen> createState() => _RecetaDetalleScreenState();
}

class _RecetaDetalleScreenState extends State<RecetaDetalleScreen> {
  RecetaDetalle? _receta;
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
      final receta = await widget.api.obtener(token, widget.resumen.id);
      if (mounted) setState(() => _receta = receta);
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
    final resumen = _receta?.resumen ?? widget.resumen;

    Widget seccion(String titulo) => Padding(
          padding: const EdgeInsets.only(top: 24, bottom: 8),
          child: Semantics(header: true, child: Text(titulo, style: tema.textTheme.titleLarge)),
        );

    return Scaffold(
      appBar: AppBar(title: const Text('Receta')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 32),
        children: [
          Semantics(header: true, child: Text(resumen.titulo, style: tema.textTheme.headlineSmall)),
          if (_receta?.descripcion case final descripcion? when descripcion.isNotEmpty) ...[
            const SizedBox(height: 8),
            Text(descripcion, style: tema.textTheme.bodyLarge),
          ],
          const SizedBox(height: 12),
          DatosReceta(resumen, conRaciones: true),
          if (resumen.necesidades.isNotEmpty) ...[
            const SizedBox(height: 12),
            Wrap(
              spacing: 6,
              runSpacing: 6,
              children: [for (final n in resumen.necesidades) EtiquetaNecesidad(n)],
            ),
          ],
          if (_receta case final receta?) ...[
            seccion('Ingredientes'),
            for (final ingrediente in receta.ingredientes) _FilaIngrediente(ingrediente),
            seccion('Pasos'),
            for (final paso in receta.pasos) _FilaPaso(paso),
          ] else if (_error != null) ...[
            const SizedBox(height: 32),
            Text(_error!, textAlign: TextAlign.center),
            const SizedBox(height: 16),
            Center(child: OutlinedButton(onPressed: _cargar, child: const Text('Reintentar'))),
          ] else
            const Padding(
              padding: EdgeInsets.all(32),
              child: Center(child: CircularProgressIndicator(semanticsLabel: 'Cargando la receta')),
            ),
        ],
      ),
    );
  }
}

class _FilaIngrediente extends StatelessWidget {
  const _FilaIngrediente(this.ingrediente);

  final Ingrediente ingrediente;

  @override
  Widget build(BuildContext context) {
    final cantidad = ingrediente.cantidadTexto;
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Padding(
            padding: EdgeInsets.only(top: 2, right: 12),
            child: Icon(Icons.circle, size: 8),
          ),
          Expanded(child: Text(ingrediente.nombre, style: Theme.of(context).textTheme.bodyLarge)),
          if (cantidad.isNotEmpty)
            Text(cantidad, style: Theme.of(context).textTheme.bodyLarge?.copyWith(fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}

class _FilaPaso extends StatelessWidget {
  const _FilaPaso(this.paso);

  final Paso paso;

  @override
  Widget build(BuildContext context) {
    final colores = Theme.of(context).colorScheme;
    return Semantics(
      label: 'Paso ${paso.numero}. ${paso.descripcion}',
      excludeSemantics: true,
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 8),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            CircleAvatar(
              radius: 14,
              backgroundColor: colores.primary,
              foregroundColor: colores.onPrimary,
              child: Text('${paso.numero}', style: const TextStyle(fontSize: 14, fontWeight: FontWeight.bold)),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Padding(
                padding: const EdgeInsets.only(top: 3),
                child: Text(paso.descripcion, style: Theme.of(context).textTheme.bodyLarge),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
