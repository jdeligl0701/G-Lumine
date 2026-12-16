import '../data/receta_api.dart';
import '../models/receta.dart';
import 'busqueda_paginada.dart';

/// State of the recipe search (CU-13, CU-14): filters, results and pages.
class RecetasController extends BusquedaPaginada<FiltrosReceta, RecetaResumen> {
  RecetasController({
    required this._api,
    required super.auth,
    super.espera,
  }) : super(filtrosIniciales: const FiltrosReceta());

  final RecetaApi _api;

  List<RecetaResumen> get recetas => resultados;

  @override
  Future<PaginaDe<RecetaResumen>> pedirPagina(String token, FiltrosReceta filtros, int pagina) async {
    final resultado = await _api.buscar(token, filtros, pagina: pagina);
    return (
      elementos: resultado.recetas,
      pagina: resultado.pagina,
      total: resultado.totalElementos,
      hayMas: resultado.hayMas,
    );
  }

  @override
  Future<List<Necesidad>> pedirNecesidades(String token) => _api.necesidades(token);

  @override
  FiltrosReceta conTexto(FiltrosReceta filtros, String texto) => filtros.copiarCon(texto: texto);

  void alternarNecesidad(String codigo) {
    final seleccion = {...filtros.necesidades};
    if (!seleccion.remove(codigo)) seleccion.add(codigo);
    cambiarFiltros(filtros.copiarCon(necesidades: seleccion));
  }

  /// Filters chosen in the "Filtros" sheet. Keeps the text and the needs chips.
  void aplicarFiltros(FiltrosReceta nuevos) =>
      cambiarFiltros(nuevos.copiarCon(texto: filtros.texto, necesidades: filtros.necesidades));
}
