import 'dart:async';

import 'package:material_ui/material_ui.dart';

import '../data/api_exception.dart';
import '../data/receta_api.dart';
import '../models/receta.dart';
import 'auth_controller.dart';

/// State of the recipe search (CU-13, CU-14): filters, results and pages.
class RecetasController extends ChangeNotifier {
  RecetasController({
    required this._api,
    required this._auth,
    this.espera = const Duration(milliseconds: 400),
  });

  final RecetaApi _api;
  final AuthController _auth;

  /// Time to wait after the last key before searching, so it does not search on every letter.
  final Duration espera;

  FiltrosReceta _filtros = const FiltrosReceta();
  List<Necesidad> _necesidades = const [];
  List<RecetaResumen> _recetas = const [];
  int _total = 0;
  int _pagina = 0;
  bool _hayMas = false;
  bool _cargando = false;
  bool _cargandoMas = false;
  String? _error;

  Timer? _temporizador;
  int _busqueda = 0; // Number of the latest search: older answers are ignored
  bool _cerrado = false;

  FiltrosReceta get filtros => _filtros;
  List<Necesidad> get necesidades => _necesidades;
  List<RecetaResumen> get recetas => _recetas;
  int get total => _total;
  bool get hayMas => _hayMas;
  bool get cargando => _cargando;
  bool get cargandoMas => _cargandoMas;
  String? get error => _error;

  /// Loads the dietary needs for the chips and the first results.
  Future<void> iniciar() => Future.wait([_cargarNecesidades(), buscar()]);

  /// Search by name, after a short pause in the typing.
  void cambiarTexto(String texto) {
    _filtros = _filtros.copiarCon(texto: texto);
    _temporizador?.cancel();
    _temporizador = Timer(espera, buscar);
  }

  void alternarNecesidad(String codigo) {
    final seleccion = {..._filtros.necesidades};
    if (!seleccion.remove(codigo)) seleccion.add(codigo);
    _filtros = _filtros.copiarCon(necesidades: seleccion);
    buscar();
  }

  /// Filters chosen in the "Filtros" sheet. Keeps the text and the needs chips.
  void aplicarFiltros(FiltrosReceta nuevos) {
    _filtros = nuevos.copiarCon(texto: _filtros.texto, necesidades: _filtros.necesidades);
    buscar();
  }

  /// CU-14, 3b: back to the full catalog.
  void quitarFiltros() {
    _filtros = const FiltrosReceta();
    buscar();
  }

  Future<void> buscar() async {
    _temporizador?.cancel();
    final token = _auth.sesion?.token;
    if (token == null) return;
    final numero = ++_busqueda;
    _cargando = true;
    _cargandoMas = false;
    _error = null;
    _avisar();
    try {
      final pagina = await _api.buscar(token, _filtros);
      if (numero != _busqueda) return;
      _recetas = pagina.recetas;
      _total = pagina.totalElementos;
      _pagina = pagina.pagina;
      _hayMas = pagina.hayMas;
    } on ApiException catch (e) {
      if (numero != _busqueda) return;
      await _tratarError(e);
    } finally {
      if (numero == _busqueda) {
        _cargando = false;
        _avisar();
      }
    }
  }

  /// Next page, when the user reaches the end of the list.
  Future<void> cargarMas() async {
    final token = _auth.sesion?.token;
    if (token == null || !_hayMas || _cargando || _cargandoMas) return;
    final numero = _busqueda;
    _cargandoMas = true;
    _avisar();
    try {
      final pagina = await _api.buscar(token, _filtros, pagina: _pagina + 1);
      if (numero != _busqueda) return;
      _recetas = [..._recetas, ...pagina.recetas];
      _total = pagina.totalElementos;
      _pagina = pagina.pagina;
      _hayMas = pagina.hayMas;
    } on ApiException catch (e) {
      if (numero != _busqueda) return;
      await _tratarError(e);
    } finally {
      if (numero == _busqueda) {
        _cargandoMas = false;
        _avisar();
      }
    }
  }

  Future<void> _cargarNecesidades() async {
    final token = _auth.sesion?.token;
    if (token == null || _necesidades.isNotEmpty) return;
    try {
      _necesidades = await _api.necesidades(token);
      _avisar();
    } on ApiException {
      // Without the list the chips are not shown; the search still works
    }
  }

  Future<void> _tratarError(ApiException e) async {
    if (e.status == 401) {
      // The token has expired or is not valid: back to the login
      await _auth.cerrarSesion();
      return;
    }
    _error = e.mensaje;
  }

  void _avisar() {
    if (!_cerrado) notifyListeners();
  }

  @override
  void dispose() {
    _cerrado = true;
    _temporizador?.cancel();
    super.dispose();
  }
}
