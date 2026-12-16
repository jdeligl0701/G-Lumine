/// Food cards with the data of Open Food Facts, as the backend returns them
/// (see "Alimentos" in docs/api.md).
library;

import 'receta.dart' show Necesidad;

/// Number in Spanish format, with up to two decimals: 34.9 → "34,9"; 4.0 → "4".
String numeroEnEspanol(double valor) {
  final texto = valor.toStringAsFixed(2).replaceFirst(RegExp(r'\.?0+$'), '');
  return texto.replaceAll('.', ',');
}

/// Food in the list of results.
class AlimentoResumen {
  const AlimentoResumen({
    required this.id,
    required this.nombre,
    required this.necesidades,
    this.marca,
    this.categoria,
    this.hidratos,
    this.por100ml = false,
  });

  final int id;
  final String nombre;
  final String? marca;
  final String? categoria;

  /// Carbohydrates per 100 g (or 100 ml): the value that matters most for insulin.
  final double? hidratos;
  final bool por100ml;
  final List<Necesidad> necesidades;

  /// "100 g" or "100 ml".
  String get base => por100ml ? '100 ml' : '100 g';

  factory AlimentoResumen.fromJson(Map<String, dynamic> json) => AlimentoResumen(
        id: json['id'] as int,
        nombre: json['nombre'] as String,
        marca: json['marca'] as String?,
        categoria: json['categoria'] as String?,
        hidratos: (json['hidratos'] as num?)?.toDouble(),
        por100ml: json['por100ml'] as bool? ?? false,
        necesidades: [
          for (final n in json['necesidades'] as List? ?? const [])
            Necesidad.fromJson(n as Map<String, dynamic>),
        ],
      );
}

/// Nutritional values per 100 g (or 100 ml). Any of them may be missing.
class Nutrientes {
  const Nutrientes({
    this.kcal,
    this.hidratos,
    this.azucares,
    this.grasas,
    this.proteinas,
    this.fibra,
    this.sal,
    this.por100ml = false,
  });

  final double? kcal;
  final double? hidratos;
  final double? azucares;
  final double? grasas;
  final double? proteinas;
  final double? fibra;
  final double? sal;
  final bool por100ml;

  factory Nutrientes.fromJson(Map<String, dynamic> json) {
    double? numero(String clave) => (json[clave] as num?)?.toDouble();
    return Nutrientes(
      kcal: numero('kcal'),
      hidratos: numero('hidratos'),
      azucares: numero('azucares'),
      grasas: numero('grasas'),
      proteinas: numero('proteinas'),
      fibra: numero('fibra'),
      sal: numero('sal'),
      por100ml: json['por100ml'] as bool? ?? false,
    );
  }
}

/// Full food card (RF-05).
class AlimentoDetalle {
  const AlimentoDetalle({
    required this.resumen,
    required this.nutrientes,
    required this.fuente,
    this.codigoOff,
    this.ingredientes,
    this.urlFuente,
    this.actualizadoEn,
  });

  final AlimentoResumen resumen;
  final Nutrientes nutrientes;
  final String? codigoOff;
  final String? ingredientes;

  /// Where the data comes from, for example "Open Food Facts".
  final String fuente;
  final String? urlFuente;
  final DateTime? actualizadoEn;

  factory AlimentoDetalle.fromJson(Map<String, dynamic> json) {
    final nutrientes = Nutrientes.fromJson(json['nutrientes'] as Map<String, dynamic>? ?? const {});
    return AlimentoDetalle(
      resumen: AlimentoResumen.fromJson({
        ...json,
        'hidratos': nutrientes.hidratos,
        'por100ml': nutrientes.por100ml,
      }),
      nutrientes: nutrientes,
      codigoOff: json['codigoOff'] as String?,
      ingredientes: json['ingredientes'] as String?,
      fuente: json['fuente'] as String? ?? 'Open Food Facts',
      urlFuente: json['urlFuente'] as String?,
      actualizadoEn: DateTime.tryParse(json['actualizadoEn'] as String? ?? '')?.toLocal(),
    );
  }
}

/// One page of the search.
class PaginaAlimentos {
  const PaginaAlimentos({
    required this.alimentos,
    required this.pagina,
    required this.totalElementos,
    required this.totalPaginas,
  });

  final List<AlimentoResumen> alimentos;
  final int pagina;
  final int totalElementos;
  final int totalPaginas;

  bool get hayMas => pagina + 1 < totalPaginas;

  factory PaginaAlimentos.fromJson(Map<String, dynamic> json) => PaginaAlimentos(
        alimentos: [
          for (final a in json['contenido'] as List) AlimentoResumen.fromJson(a as Map<String, dynamic>),
        ],
        pagina: json['pagina'] as int,
        totalElementos: json['totalElementos'] as int,
        totalPaginas: json['totalPaginas'] as int,
      );
}
