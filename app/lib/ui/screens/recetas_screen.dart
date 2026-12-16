import 'package:material_ui/material_ui.dart';

import '../../data/receta_api.dart';
import '../../logic/auth_controller.dart';
import '../../logic/recetas_controller.dart';
import '../../models/receta.dart';
import '../widgets/aviso_centrado.dart';
import '../widgets/chips_necesidades.dart';
import '../widgets/etiqueta_necesidad.dart';
import '../widgets/filtros_sheet.dart';
import '../widgets/mensaje_error.dart';
import 'receta_detalle_screen.dart';

/// Recipe catalog with search and filters (CU-13, CU-14; RF-06, RF-07, RF-08).
class RecetasScreen extends StatefulWidget {
  const RecetasScreen({super.key, required this.api, required this.auth});

  final RecetaApi api;
  final AuthController auth;

  @override
  State<RecetasScreen> createState() => _RecetasScreenState();
}

class _RecetasScreenState extends State<RecetasScreen> {
  late final RecetasController _recetas = RecetasController(api: widget.api, auth: widget.auth)..iniciar();
  final _texto = TextEditingController();

  @override
  void dispose() {
    _recetas.dispose();
    _texto.dispose();
    super.dispose();
  }

  Future<void> _abrirFiltros() async {
    final elegidos = await mostrarFiltros(context, _recetas.filtros);
    if (elegidos != null) _recetas.aplicarFiltros(elegidos);
  }

  void _quitarFiltros() {
    _texto.clear();
    _recetas.quitarFiltros();
  }

  void _abrirReceta(RecetaResumen receta) {
    Navigator.of(context).push(MaterialPageRoute<void>(
      builder: (_) => RecetaDetalleScreen(api: widget.api, auth: widget.auth, resumen: receta),
    ));
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: _recetas,
      builder: (context, _) {
        final avanzados = _recetas.filtros.filtrosAvanzados;
        return Scaffold(
          appBar: AppBar(
            title: const Text('Recetas'),
            actions: [
              IconButton(
                tooltip: avanzados == 0 ? 'Filtros' : 'Filtros ($avanzados en uso)',
                onPressed: _abrirFiltros,
                icon: Badge(
                  isLabelVisible: avanzados > 0,
                  // The tooltip already says how many: the number alone would be read as "2"
                  label: ExcludeSemantics(child: Text('$avanzados')),
                  child: const Icon(Icons.tune),
                ),
              ),
            ],
          ),
          body: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 8, 16, 8),
                child: TextField(
                  controller: _texto,
                  onChanged: _recetas.cambiarTexto,
                  textInputAction: TextInputAction.search,
                  decoration: InputDecoration(
                    labelText: 'Buscar recetas',
                    prefixIcon: const Icon(Icons.search),
                    suffixIcon: _texto.text.isEmpty
                        ? null
                        : IconButton(
                            tooltip: 'Borrar búsqueda',
                            icon: const Icon(Icons.clear),
                            onPressed: () {
                              _texto.clear();
                              _recetas.cambiarTexto('');
                            },
                          ),
                  ),
                ),
              ),
              if (_recetas.necesidades.isNotEmpty)
                ChipsNecesidades(
                  necesidades: _recetas.necesidades,
                  seleccion: _recetas.filtros.necesidades,
                  alPulsar: _recetas.alternarNecesidad,
                ),
              Expanded(child: _resultados()),
            ],
          ),
        );
      },
    );
  }

  Widget _resultados() {
    if (_recetas.cargando && _recetas.recetas.isEmpty) {
      return const Center(child: CircularProgressIndicator(semanticsLabel: 'Buscando recetas'));
    }
    if (_recetas.error != null && _recetas.recetas.isEmpty) {
      return AvisoCentrado(
        icono: Icons.cloud_off,
        texto: _recetas.error!,
        boton: 'Reintentar',
        alPulsar: _recetas.buscar,
        esError: true,
      );
    }
    if (_recetas.recetas.isEmpty) {
      // CU-14, 3a: no results
      final hayFiltros = _recetas.filtros.hayFiltros || _recetas.filtros.texto.trim().isNotEmpty;
      return AvisoCentrado(
        icono: Icons.search_off,
        texto: hayFiltros
            ? 'No hay recetas que cumplan todos los filtros. Prueba a quitar alguno.'
            : 'Todavía no hay recetas.',
        boton: hayFiltros ? 'Quitar filtros' : null,
        alPulsar: hayFiltros ? _quitarFiltros : null,
      );
    }

    return RefreshIndicator(
      onRefresh: _recetas.buscar,
      child: NotificationListener<ScrollNotification>(
        onNotification: (aviso) {
          if (aviso.metrics.extentAfter < 300) _recetas.cargarMas();
          return false;
        },
        child: ListView.builder(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
          itemCount: _recetas.recetas.length + 1,
          itemBuilder: (context, i) {
            if (i == 0) {
              final total = _recetas.total;
              return Padding(
                padding: const EdgeInsets.only(bottom: 8),
                child: Semantics(
                  liveRegion: true,
                  child: Text(
                    total == 1 ? '1 receta' : '$total recetas',
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                ),
              );
            }
            final receta = _recetas.recetas[i - 1];
            final esUltima = i == _recetas.recetas.length;
            // stretch: every card takes the full width, whatever the length of its title
            return Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                _TarjetaReceta(receta: receta, alPulsar: () => _abrirReceta(receta)),
                if (esUltima && _recetas.cargandoMas)
                  const Padding(
                    padding: EdgeInsets.all(16),
                    child: Center(child: CircularProgressIndicator(semanticsLabel: 'Cargando más recetas')),
                  ),
                if (esUltima && _recetas.error != null) ...[
                  const SizedBox(height: 8),
                  MensajeError(_recetas.error!),
                ],
              ],
            );
          },
        ),
      ),
    );
  }
}

class _TarjetaReceta extends StatelessWidget {
  const _TarjetaReceta({required this.receta, required this.alPulsar});

  final RecetaResumen receta;
  final VoidCallback alPulsar;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: alPulsar,
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(receta.titulo, style: Theme.of(context).textTheme.titleMedium),
              const SizedBox(height: 8),
              DatosReceta(receta),
              if (receta.necesidades.isNotEmpty) ...[
                const SizedBox(height: 12),
                Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: [for (final n in receta.necesidades) EtiquetaNecesidad(n)],
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
