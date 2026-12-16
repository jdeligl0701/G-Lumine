import '../data/alimento_api.dart';
import '../models/alimento.dart';
import '../models/receta.dart' show Necesidad;
import 'busqueda_paginada.dart';

/// State of the food search (CU-12, CU-14): text, dietary needs, results and pages.
class AlimentosController extends BusquedaPaginada<FiltrosAlimento, AlimentoResumen> {
  AlimentosController({
    required this._api,
    required super.auth,
    super.espera,
  }) : super(filtrosIniciales: const FiltrosAlimento());

  /// Foods are not labelled "Diabetes" (see ConversorProductoOff in the backend):
  /// the card shows the carbohydrates instead. So that chip is not offered.
  static const necesidadesSinEtiqueta = {'DIABETES'};

  final AlimentoApi _api;

  List<AlimentoResumen> get alimentos => resultados;

  @override
  Future<PaginaDe<AlimentoResumen>> pedirPagina(String token, FiltrosAlimento filtros, int pagina) async {
    final resultado = await _api.buscar(token, filtros, pagina: pagina);
    return (
      elementos: resultado.alimentos,
      pagina: resultado.pagina,
      total: resultado.totalElementos,
      hayMas: resultado.hayMas,
    );
  }

  @override
  Future<List<Necesidad>> pedirNecesidades(String token) async => [
        for (final n in await _api.necesidades(token))
          if (!necesidadesSinEtiqueta.contains(n.codigo)) n,
      ];

  @override
  FiltrosAlimento conTexto(FiltrosAlimento filtros, String texto) => filtros.copiarCon(texto: texto);

  void alternarNecesidad(String codigo) {
    final seleccion = {...filtros.necesidades};
    if (!seleccion.remove(codigo)) seleccion.add(codigo);
    cambiarFiltros(filtros.copiarCon(necesidades: seleccion));
  }
}
