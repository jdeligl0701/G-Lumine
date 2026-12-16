import '../models/receta.dart';
import 'api_client.dart';

/// Search filters (RF-08). The ones given are combined: a recipe must meet all of them.
class FiltrosReceta {
  const FiltrosReceta({
    this.texto = '',
    this.necesidades = const {},
    this.categoria,
    this.dificultad,
    this.tiempoMaximo,
    this.ingrediente = '',
  });

  final String texto;

  /// Codes, for example {'VEGANA', 'CELIAQUIA'}: the recipe must have all of them.
  final Set<String> necesidades;
  final String? categoria;
  final Dificultad? dificultad;
  final int? tiempoMaximo;
  final String ingrediente;

  /// Filters other than the text search are in use.
  bool get hayFiltros =>
      necesidades.isNotEmpty ||
      categoria != null ||
      dificultad != null ||
      tiempoMaximo != null ||
      ingrediente.trim().isNotEmpty;

  /// How many filters of the "Filtros" sheet are in use (not counting the needs chips).
  int get filtrosAvanzados => [
        categoria != null,
        dificultad != null,
        tiempoMaximo != null,
        ingrediente.trim().isNotEmpty,
      ].where((usado) => usado).length;

  FiltrosReceta copiarCon({
    String? texto,
    Set<String>? necesidades,
    String? Function()? categoria,
    Dificultad? Function()? dificultad,
    int? Function()? tiempoMaximo,
    String? ingrediente,
  }) =>
      FiltrosReceta(
        texto: texto ?? this.texto,
        necesidades: necesidades ?? this.necesidades,
        categoria: categoria != null ? categoria() : this.categoria,
        dificultad: dificultad != null ? dificultad() : this.dificultad,
        tiempoMaximo: tiempoMaximo != null ? tiempoMaximo() : this.tiempoMaximo,
        ingrediente: ingrediente ?? this.ingrediente,
      );
}

/// Calls to the recipe endpoints (RF-06, RF-07, RF-08). See docs/api.md.
class RecetaApi {
  RecetaApi(this._api);

  final ApiClient _api;

  static const tamanoPagina = 20;

  Future<PaginaRecetas> buscar(String token, FiltrosReceta filtros, {int pagina = 0}) async {
    final json = await _api.get('/api/recetas', token: token, query: {
      'q': filtros.texto.trim(),
      'necesidad': filtros.necesidades,
      'categoria': filtros.categoria,
      'dificultad': filtros.dificultad?.codigo,
      'tiempoMax': filtros.tiempoMaximo,
      'ingrediente': filtros.ingrediente.trim(),
      'pagina': pagina,
      'tamano': tamanoPagina,
    });
    return PaginaRecetas.fromJson(json as Map<String, dynamic>);
  }

  Future<RecetaDetalle> obtener(String token, int id) async {
    final json = await _api.get('/api/recetas/$id', token: token);
    return RecetaDetalle.fromJson(json as Map<String, dynamic>);
  }

  Future<List<Necesidad>> necesidades(String token) async {
    final json = await _api.get('/api/necesidades', token: token);
    return [for (final n in json as List) Necesidad.fromJson(n as Map<String, dynamic>)];
  }
}
