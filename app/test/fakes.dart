import 'dart:convert';

import 'package:glumine/data/api_client.dart';
import 'package:glumine/data/auth_api.dart';
import 'package:glumine/data/receta_api.dart';
import 'package:glumine/data/sesion_storage.dart';
import 'package:glumine/logic/auth_controller.dart';
import 'package:glumine/models/sesion.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

/// Session storage in memory, instead of the phone's secure storage.
class MemoriaSesionStorage implements SesionStorage {
  Sesion? guardada;

  @override
  Future<Sesion?> leer() async => guardada;

  @override
  Future<void> guardar(Sesion sesion) async => guardada = sesion;

  @override
  Future<void> borrar() async => guardada = null;
}

/// Fake backend: answers like the real one (see docs/api.md).
/// Accounts: ana@mail.com / contrasena123. Valid token: "token-valido".
class BackendFalso {
  bool sinConexion = false;

  /// From now on the server rejects the token (as if it had expired).
  bool tokenRechazado = false;
  final peticiones = <http.Request>[];

  /// Recipe searches received, to check which filters the app sent.
  Iterable<Uri> get busquedas =>
      peticiones.where((p) => p.url.path == '/api/recetas').map((p) => p.url);

  late final client = MockClient((peticion) async {
    peticiones.add(peticion);
    if (sinConexion) throw http.ClientException('Connection refused');
    final cuerpo = peticion.body.isEmpty
        ? <String, dynamic>{}
        : jsonDecode(peticion.body) as Map<String, dynamic>;
    final ruta = peticion.url.path;
    final conToken = !tokenRechazado && peticion.headers['Authorization'] == 'Bearer token-valido';

    // Like the real backend: the email does not depend on capital letters
    final email = (cuerpo['email'] as String?)?.trim().toLowerCase();

    switch (ruta) {
      case '/api/auth/login':
        if (email == 'ana@mail.com' && cuerpo['password'] == 'contrasena123') {
          return _json(200, respuestaSesion());
        }
        return _json(401, {'status': 401, 'detail': 'El correo o la contraseña no son correctos'});
      case '/api/auth/register':
        if (email == 'ana@mail.com') {
          return _json(409, {'status': 409, 'detail': 'Ya existe una cuenta con ese correo'});
        }
        return _json(201, respuestaSesion(email: email!, nombre: cuerpo['nombre'] as String));
    }

    if (!conToken) return http.Response('', 401);

    if (ruta == '/api/usuarios/me') return _json(200, usuarioJson(nombre: 'Ana actualizada'));
    if (ruta == '/api/necesidades') return _json(200, necesidades);
    if (ruta == '/api/recetas') return _json(200, _buscar(peticion.url));
    final detalle = RegExp(r'^/api/recetas/(\d+)$').firstMatch(ruta);
    if (detalle != null) {
      final id = int.parse(detalle.group(1)!);
      final receta = recetas.where((r) => r['id'] == id).firstOrNull;
      return receta == null
          ? _json(404, {'status': 404, 'detail': 'La receta no existe'})
          : _json(200, receta);
    }
    return _json(404, {});
  });

  ApiClient get apiClient => ApiClient(client: client, baseUrl: 'http://backend');

  AuthController controlador(MemoriaSesionStorage storage) =>
      AuthController(api: AuthApi(apiClient), storage: storage);

  RecetaApi get recetaApi => RecetaApi(apiClient);

  /// Same filters as the backend (RecetaFiltros): all of them must be met.
  Map<String, dynamic> _buscar(Uri url) {
    final q = url.queryParameters['q']?.toLowerCase() ?? '';
    final pedidas = url.queryParametersAll['necesidad'] ?? const [];
    final dificultad = url.queryParameters['dificultad'];
    final tiempoMax = int.tryParse(url.queryParameters['tiempoMax'] ?? '');
    final categoria = url.queryParameters['categoria']?.toLowerCase();
    final ingrediente = url.queryParameters['ingrediente']?.toLowerCase();
    final pagina = int.tryParse(url.queryParameters['pagina'] ?? '') ?? 0;
    final tamano = int.tryParse(url.queryParameters['tamano'] ?? '') ?? 20;

    final encontradas = recetas.where((r) {
      final codigos = (r['necesidades'] as List).map((n) => n['codigo']).toSet();
      final ingredientes = (r['ingredientes'] as List).map((i) => (i['nombre'] as String).toLowerCase());
      return (r['titulo'] as String).toLowerCase().contains(q) &&
          pedidas.every(codigos.contains) &&
          (dificultad == null || r['dificultad'] == dificultad) &&
          (tiempoMax == null || (r['tiempoMinutos'] as int) <= tiempoMax) &&
          (categoria == null || (r['categoria'] as String).toLowerCase() == categoria) &&
          (ingrediente == null || ingredientes.any((i) => i.contains(ingrediente)));
    }).toList();

    final total = encontradas.length;
    final paginas = (total / tamano).ceil();
    return {
      'contenido': encontradas.skip(pagina * tamano).take(tamano).toList(),
      'pagina': pagina,
      'tamano': tamano,
      'totalElementos': total,
      'totalPaginas': paginas,
    };
  }

  static const necesidades = [
    {'codigo': 'DIABETES', 'nombre': 'Diabetes'},
    {'codigo': 'CELIAQUIA', 'nombre': 'Sin gluten (celiaquía)'},
    {'codigo': 'SIN_LACTOSA', 'nombre': 'Sin lactosa'},
    {'codigo': 'VEGETARIANA', 'nombre': 'Vegetariana'},
    {'codigo': 'VEGANA', 'nombre': 'Vegana'},
  ];

  static Map<String, String> _n(String codigo) => necesidades.firstWhere((n) => n['codigo'] == codigo);

  /// Recipes of the fake backend. Tests can add more (for example, to try pages).
  final recetas = <Map<String, dynamic>>[
    {
      'id': 1,
      'titulo': 'Ensalada de garbanzos',
      'descripcion': 'Ensalada fresca de legumbres.',
      'categoria': 'Comida',
      'dificultad': 'FACIL',
      'tiempoMinutos': 15,
      'raciones': 2,
      'imagenUrl': null,
      'necesidades': [_n('VEGANA'), _n('CELIAQUIA')],
      'ingredientes': [
        {'nombre': 'Garbanzos cocidos', 'cantidad': 400.0, 'unidad': 'g'},
        {'nombre': 'Cebolla morada', 'cantidad': 0.5, 'unidad': 'unidad'},
        {'nombre': 'Sal', 'cantidad': null, 'unidad': null},
      ],
      'pasos': [
        {'numero': 1, 'descripcion': 'Escurre los garbanzos.'},
        {'numero': 2, 'descripcion': 'Mezcla y aliña.'},
      ],
    },
    {
      'id': 2,
      'titulo': 'Lentejas estofadas',
      'descripcion': null,
      'categoria': 'Comida',
      'dificultad': 'MEDIA',
      'tiempoMinutos': 50,
      'raciones': 4,
      'imagenUrl': null,
      'necesidades': [_n('VEGANA'), _n('DIABETES')],
      'ingredientes': [
        {'nombre': 'Lentejas', 'cantidad': 300.0, 'unidad': 'g'},
      ],
      'pasos': [
        {'numero': 1, 'descripcion': 'Cuece las lentejas.'},
      ],
    },
    {
      'id': 3,
      'titulo': 'Tortilla de calabacín',
      'descripcion': null,
      'categoria': 'Cena',
      'dificultad': 'MEDIA',
      'tiempoMinutos': 30,
      'raciones': 3,
      'imagenUrl': null,
      'necesidades': [_n('DIABETES'), _n('VEGETARIANA')],
      'ingredientes': [
        {'nombre': 'Huevos', 'cantidad': 4.0, 'unidad': 'unidades'},
      ],
      'pasos': [
        {'numero': 1, 'descripcion': 'Bate los huevos.'},
      ],
    },
  ];

  static Map<String, dynamic> usuarioJson({String email = 'ana@mail.com', String nombre = 'Ana'}) => {
        'id': 1,
        'email': email,
        'nombre': nombre,
        'unidadGlucosa': 'MG_DL',
        'consentimientoEn': null,
        'avisoAceptadoEn': null,
        'creadoEn': '2026-12-16T09:00:00Z',
      };

  static Map<String, dynamic> respuestaSesion({String email = 'ana@mail.com', String nombre = 'Ana'}) => {
        'token': 'token-valido',
        'expiraEn': DateTime.now().add(const Duration(hours: 24)).toUtc().toIso8601String(),
        'usuario': usuarioJson(email: email, nombre: nombre),
      };

  static http.Response _json(int status, Object cuerpo) => http.Response.bytes(
        utf8.encode(jsonEncode(cuerpo)),
        status,
        headers: {'content-type': 'application/json; charset=utf-8'},
      );
}
