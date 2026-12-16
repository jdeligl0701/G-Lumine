import '../models/alimento.dart';
import '../models/receta.dart' show Necesidad;
import 'api_client.dart';

/// Search filters of the foods (RF-08). Both are combined: a food must meet them all.
class FiltrosAlimento {
  const FiltrosAlimento({this.texto = '', this.necesidades = const {}});

  final String texto;

  /// Codes, for example {'CELIAQUIA', 'SIN_LACTOSA'}: the food must have all of them.
  final Set<String> necesidades;

  bool get hayFiltros => texto.trim().isNotEmpty || necesidades.isNotEmpty;

  FiltrosAlimento copiarCon({String? texto, Set<String>? necesidades}) => FiltrosAlimento(
        texto: texto ?? this.texto,
        necesidades: necesidades ?? this.necesidades,
      );
}

/// Calls to the food endpoints (RF-05, RF-07, RF-08). See docs/api.md.
class AlimentoApi {
  AlimentoApi(this._api);

  final ApiClient _api;

  static const tamanoPagina = 20;

  Future<PaginaAlimentos> buscar(String token, FiltrosAlimento filtros, {int pagina = 0}) async {
    final json = await _api.get('/api/alimentos', token: token, query: {
      'q': filtros.texto.trim(),
      'necesidad': filtros.necesidades,
      'pagina': pagina,
      'tamano': tamanoPagina,
    });
    return PaginaAlimentos.fromJson(json as Map<String, dynamic>);
  }

  Future<AlimentoDetalle> obtener(String token, int id) async {
    final json = await _api.get('/api/alimentos/$id', token: token);
    return AlimentoDetalle.fromJson(json as Map<String, dynamic>);
  }

  Future<List<Necesidad>> necesidades(String token) async {
    final json = await _api.get('/api/necesidades', token: token);
    return [for (final n in json as List) Necesidad.fromJson(n as Map<String, dynamic>)];
  }
}
