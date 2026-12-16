/// Recipe catalog, as the backend returns it (see "Recetas" in docs/api.md).
library;

/// Dietary need label (RF-07). [nombre] is the text shown to the user.
class Necesidad {
  const Necesidad({required this.codigo, required this.nombre});

  final String codigo;
  final String nombre;

  factory Necesidad.fromJson(Map<String, dynamic> json) =>
      Necesidad(codigo: json['codigo'] as String, nombre: json['nombre'] as String);

  @override
  bool operator ==(Object other) => other is Necesidad && other.codigo == codigo;

  @override
  int get hashCode => codigo.hashCode;
}

enum Dificultad {
  facil('FACIL', 'Fácil'),
  media('MEDIA', 'Media'),
  dificil('DIFICIL', 'Difícil');

  const Dificultad(this.codigo, this.texto);

  /// Value the API uses.
  final String codigo;

  /// Text shown to the user.
  final String texto;

  static Dificultad? deCodigo(String? codigo) =>
      values.where((d) => d.codigo == codigo).firstOrNull;
}

/// Recipe in the list of results.
class RecetaResumen {
  const RecetaResumen({
    required this.id,
    required this.titulo,
    required this.categoria,
    required this.dificultad,
    required this.tiempoMinutos,
    required this.raciones,
    required this.necesidades,
    this.imagenUrl,
  });

  final int id;
  final String titulo;
  final String categoria;
  final Dificultad? dificultad;
  final int tiempoMinutos;
  final int raciones;
  final String? imagenUrl;
  final List<Necesidad> necesidades;

  factory RecetaResumen.fromJson(Map<String, dynamic> json) => RecetaResumen(
        id: (json['id'] as num).toInt(),
        titulo: json['titulo'] as String,
        categoria: json['categoria'] as String,
        dificultad: Dificultad.deCodigo(json['dificultad'] as String?),
        tiempoMinutos: (json['tiempoMinutos'] as num).toInt(),
        raciones: (json['raciones'] as num).toInt(),
        imagenUrl: json['imagenUrl'] as String?,
        necesidades: _necesidades(json['necesidades']),
      );
}

class Ingrediente {
  const Ingrediente({required this.nombre, this.cantidad, this.unidad});

  final String nombre;
  final double? cantidad;
  final String? unidad;

  /// "300 g", "0,5 unidad" or "" when there is no amount ("al gusto").
  String get cantidadTexto {
    final c = cantidad;
    if (c == null) return '';
    final numero = c == c.roundToDouble() ? c.toInt().toString() : c.toString().replaceAll('.', ',');
    return unidad == null ? numero : '$numero $unidad';
  }

  factory Ingrediente.fromJson(Map<String, dynamic> json) => Ingrediente(
        nombre: json['nombre'] as String,
        cantidad: (json['cantidad'] as num?)?.toDouble(),
        unidad: json['unidad'] as String?,
      );
}

class Paso {
  const Paso({required this.numero, required this.descripcion});

  final int numero;
  final String descripcion;

  factory Paso.fromJson(Map<String, dynamic> json) =>
      Paso(numero: (json['numero'] as num).toInt(), descripcion: json['descripcion'] as String);
}

/// Full recipe (RF-06).
class RecetaDetalle {
  const RecetaDetalle({
    required this.resumen,
    required this.ingredientes,
    required this.pasos,
    this.descripcion,
  });

  final RecetaResumen resumen;
  final String? descripcion;
  final List<Ingrediente> ingredientes;
  final List<Paso> pasos;

  factory RecetaDetalle.fromJson(Map<String, dynamic> json) => RecetaDetalle(
        resumen: RecetaResumen.fromJson(json),
        descripcion: json['descripcion'] as String?,
        ingredientes: [
          for (final i in json['ingredientes'] as List? ?? const []) Ingrediente.fromJson(i as Map<String, dynamic>),
        ],
        pasos: [
          for (final p in json['pasos'] as List? ?? const []) Paso.fromJson(p as Map<String, dynamic>),
        ],
      );
}

/// One page of search results. [pagina] starts at 0.
class PaginaRecetas {
  const PaginaRecetas({
    required this.recetas,
    required this.pagina,
    required this.totalElementos,
    required this.totalPaginas,
  });

  final List<RecetaResumen> recetas;
  final int pagina;
  final int totalElementos;
  final int totalPaginas;

  bool get hayMas => pagina + 1 < totalPaginas;

  factory PaginaRecetas.fromJson(Map<String, dynamic> json) => PaginaRecetas(
        recetas: [
          for (final r in json['contenido'] as List) RecetaResumen.fromJson(r as Map<String, dynamic>),
        ],
        pagina: (json['pagina'] as num).toInt(),
        totalElementos: (json['totalElementos'] as num).toInt(),
        totalPaginas: (json['totalPaginas'] as num).toInt(),
      );
}

List<Necesidad> _necesidades(Object? json) => [
      for (final n in json as List? ?? const []) Necesidad.fromJson(n as Map<String, dynamic>),
    ];
