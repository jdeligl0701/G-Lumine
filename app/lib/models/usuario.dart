/// User account, as the backend returns it (see docs/api.md).
class Usuario {
  const Usuario({
    required this.id,
    required this.email,
    required this.nombre,
    required this.unidadGlucosa,
    this.consentimientoEn,
    this.avisoAceptadoEn,
  });

  final int id;
  final String email;
  final String nombre;

  /// MG_DL or MMOL_L.
  final String unidadGlucosa;

  /// Null until the user accepts the processing of health data (CU-03).
  final DateTime? consentimientoEn;

  /// Null until the user accepts the informative notice (CU-03).
  final DateTime? avisoAceptadoEn;

  factory Usuario.fromJson(Map<String, dynamic> json) => Usuario(
        id: (json['id'] as num).toInt(),
        email: json['email'] as String,
        nombre: json['nombre'] as String,
        unidadGlucosa: json['unidadGlucosa'] as String? ?? 'MG_DL',
        consentimientoEn: _fecha(json['consentimientoEn']),
        avisoAceptadoEn: _fecha(json['avisoAceptadoEn']),
      );

  Map<String, dynamic> toJson() => {
        'id': id,
        'email': email,
        'nombre': nombre,
        'unidadGlucosa': unidadGlucosa,
        'consentimientoEn': consentimientoEn?.toIso8601String(),
        'avisoAceptadoEn': avisoAceptadoEn?.toIso8601String(),
      };

  static DateTime? _fecha(Object? valor) =>
      valor is String ? DateTime.parse(valor) : null;
}
