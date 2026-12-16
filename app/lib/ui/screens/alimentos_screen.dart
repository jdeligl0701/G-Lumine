import 'package:material_ui/material_ui.dart';

import '../../data/alimento_api.dart';
import '../../logic/alimentos_controller.dart';
import '../../logic/auth_controller.dart';
import '../../models/alimento.dart';
import '../widgets/aviso_centrado.dart';
import '../widgets/aviso_fuente.dart';
import '../widgets/chips_necesidades.dart';
import '../widgets/etiqueta_necesidad.dart';
import '../widgets/mensaje_error.dart';
import 'alimento_detalle_screen.dart';

/// Food search with the data of Open Food Facts (CU-12, CU-14; RF-05, RF-07, RF-08).
class AlimentosScreen extends StatefulWidget {
  const AlimentosScreen({super.key, required this.api, required this.auth});

  final AlimentoApi api;
  final AuthController auth;

  @override
  State<AlimentosScreen> createState() => _AlimentosScreenState();
}

class _AlimentosScreenState extends State<AlimentosScreen> {
  late final AlimentosController _alimentos = AlimentosController(api: widget.api, auth: widget.auth)..iniciar();
  final _texto = TextEditingController();

  @override
  void dispose() {
    _alimentos.dispose();
    _texto.dispose();
    super.dispose();
  }

  void _quitarFiltros() {
    _texto.clear();
    _alimentos.quitarFiltros();
  }

  void _abrirAlimento(AlimentoResumen alimento) {
    Navigator.of(context).push(MaterialPageRoute<void>(
      builder: (_) => AlimentoDetalleScreen(api: widget.api, auth: widget.auth, resumen: alimento),
    ));
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: _alimentos,
      builder: (context, _) => Scaffold(
        appBar: AppBar(title: const Text('Alimentos')),
        body: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 8),
              child: TextField(
                controller: _texto,
                onChanged: _alimentos.cambiarTexto,
                textInputAction: TextInputAction.search,
                decoration: InputDecoration(
                  labelText: 'Buscar alimentos',
                  hintText: 'Por ejemplo: pan sin gluten',
                  prefixIcon: const Icon(Icons.search),
                  suffixIcon: _texto.text.isEmpty
                      ? null
                      : IconButton(
                          tooltip: 'Borrar búsqueda',
                          icon: const Icon(Icons.clear),
                          onPressed: () {
                            _texto.clear();
                            _alimentos.cambiarTexto('');
                          },
                        ),
                ),
              ),
            ),
            if (_alimentos.necesidades.isNotEmpty)
              ChipsNecesidades(
                necesidades: _alimentos.necesidades,
                seleccion: _alimentos.filtros.necesidades,
                alPulsar: _alimentos.alternarNecesidad,
              ),
            Expanded(child: _resultados()),
          ],
        ),
      ),
    );
  }

  Widget _resultados() {
    if (_alimentos.cargando && _alimentos.alimentos.isEmpty) {
      return const Center(child: CircularProgressIndicator(semanticsLabel: 'Buscando alimentos'));
    }
    if (_alimentos.error != null && _alimentos.alimentos.isEmpty) {
      return AvisoCentrado(
        icono: Icons.cloud_off,
        texto: _alimentos.error!,
        boton: 'Reintentar',
        alPulsar: _alimentos.buscar,
        esError: true,
      );
    }
    if (_alimentos.alimentos.isEmpty) {
      if (!_alimentos.filtros.hayFiltros) {
        // Nothing searched yet: the saved foods appear here as people search them
        return const AvisoCentrado(
          icono: Icons.search,
          texto: 'Escribe el nombre de un alimento para ver sus hidratos de carbono, '
              'sus ingredientes y sus etiquetas.',
        );
      }
      // CU-14, 3a: no results
      return AvisoCentrado(
        icono: Icons.search_off,
        texto: 'No hay alimentos que cumplan la búsqueda y los filtros. Prueba con otras palabras o quita algún filtro.',
        boton: 'Quitar filtros',
        alPulsar: _quitarFiltros,
      );
    }

    final lista = _alimentos.alimentos;
    return RefreshIndicator(
      onRefresh: _alimentos.buscar,
      child: NotificationListener<ScrollNotification>(
        onNotification: (aviso) {
          if (aviso.metrics.extentAfter < 300) _alimentos.cargarMas();
          return false;
        },
        child: ListView.builder(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
          itemCount: lista.length + 2,
          itemBuilder: (context, i) {
            if (i == 0) {
              final total = _alimentos.total;
              return Padding(
                padding: const EdgeInsets.only(bottom: 8),
                child: Semantics(
                  liveRegion: true,
                  child: Text(
                    total == 1 ? '1 alimento' : '$total alimentos',
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                ),
              );
            }
            if (i == lista.length + 1) {
              return Column(
                children: [
                  if (_alimentos.cargandoMas)
                    const Padding(
                      padding: EdgeInsets.all(16),
                      child: CircularProgressIndicator(semanticsLabel: 'Cargando más alimentos'),
                    ),
                  if (_alimentos.error != null) ...[
                    const SizedBox(height: 8),
                    MensajeError(_alimentos.error!),
                  ],
                  const Padding(padding: EdgeInsets.only(top: 8), child: AvisoFuente()),
                ],
              );
            }
            final alimento = lista[i - 1];
            return _TarjetaAlimento(alimento: alimento, alPulsar: () => _abrirAlimento(alimento));
          },
        ),
      ),
    );
  }
}

class _TarjetaAlimento extends StatelessWidget {
  const _TarjetaAlimento({required this.alimento, required this.alPulsar});

  final AlimentoResumen alimento;
  final VoidCallback alPulsar;

  @override
  Widget build(BuildContext context) {
    final tema = Theme.of(context);
    final secundario = tema.textTheme.bodyMedium?.copyWith(color: tema.colorScheme.onSurfaceVariant);
    final subtitulo = [alimento.marca, alimento.categoria].whereType<String>().join(' · ');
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
              Text(alimento.nombre, style: tema.textTheme.titleMedium),
              if (subtitulo.isNotEmpty) ...[
                const SizedBox(height: 2),
                Text(subtitulo, style: secundario),
              ],
              const SizedBox(height: 8),
              Text(
                alimento.hidratos == null
                    ? 'Hidratos de carbono: sin dato'
                    : 'Hidratos de carbono: ${numeroEnEspanol(alimento.hidratos!)} g por ${alimento.base}',
                style: tema.textTheme.bodyMedium?.copyWith(fontWeight: FontWeight.w600),
              ),
              if (alimento.necesidades.isNotEmpty) ...[
                const SizedBox(height: 12),
                Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: [for (final n in alimento.necesidades) EtiquetaNecesidad(n)],
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
