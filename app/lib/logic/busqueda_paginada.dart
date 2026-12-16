import 'dart:async';

import 'package:material_ui/material_ui.dart';

import '../data/api_exception.dart';
import '../models/receta.dart';
import 'auth_controller.dart';

/// One page of results, whatever they are (recipes or foods).
typedef PaginaDe<T> = ({List<T> elementos, int pagina, int total, bool hayMas});

/// Search with filters and pages, shared by recipes and foods (CU-14, RF-08).
///
/// - Waits [espera] after the last key before searching, so it does not search on every letter.
/// - Ignores the answers of old searches if the user has changed the filters meanwhile.
/// - Loads the next page when the list reaches the end ([cargarMas]).
/// - If the token has expired (401), logs out, so the app goes back to the login.
///
/// [F] is the type of the filters; [T], the type of each result.
abstract class BusquedaPaginada<F, T> extends ChangeNotifier {
  BusquedaPaginada({
    required this._auth,
    required F filtrosIniciales,
    this.espera = const Duration(milliseconds: 400),
  })  : _filtrosIniciales = filtrosIniciales,
        _filtros = filtrosIniciales;

  final AuthController _auth;
  final F _filtrosIniciales;

  /// Time to wait after the last key before searching.
  final Duration espera;

  F _filtros;
  List<Necesidad> _necesidades = const [];
  List<T> _resultados = const [];
  int _total = 0;
  int _pagina = 0;
  bool _hayMas = false;
  bool _cargando = false;
  bool _cargandoMas = false;
  String? _error;

  Timer? _temporizador;
  int _busqueda = 0; // Number of the latest search: older answers are ignored
  bool _cerrado = false;
  bool _cargandoNecesidades = false;

  F get filtros => _filtros;
  List<Necesidad> get necesidades => _necesidades;
  List<T> get resultados => _resultados;
  int get total => _total;
  bool get hayMas => _hayMas;
  bool get cargando => _cargando;
  bool get cargandoMas => _cargandoMas;
  String? get error => _error;

  /// Asks the server for one page of results.
  @protected
  Future<PaginaDe<T>> pedirPagina(String token, F filtros, int pagina);

  /// Asks the server for the dietary needs, to show them as chips.
  @protected
  Future<List<Necesidad>> pedirNecesidades(String token);

  /// The same filters with another search text.
  @protected
  F conTexto(F filtros, String texto);

  /// Loads the dietary needs for the chips and the first results.
  Future<void> iniciar() => buscar();

  /// Search by name, after a short pause in the typing.
  void cambiarTexto(String texto) {
    _filtros = conTexto(_filtros, texto);
    _temporizador?.cancel();
    _temporizador = Timer(espera, buscar);
  }

  /// Changes the filters and searches at once.
  void cambiarFiltros(F nuevos) {
    _filtros = nuevos;
    buscar();
  }

  /// CU-14, 3b: back to the search without filters.
  void quitarFiltros() => cambiarFiltros(_filtrosIniciales);

  Future<void> buscar() async {
    _temporizador?.cancel();
    final token = _auth.sesion?.token;
    if (token == null) return;
    // Also asks again for the chips if they could not be loaded (for example, with no connection)
    final necesidades = _cargarNecesidades();
    final numero = ++_busqueda;
    _cargando = true;
    _cargandoMas = false;
    _error = null;
    _avisar();
    try {
      final pagina = await pedirPagina(token, _filtros, 0);
      if (numero != _busqueda) return;
      _resultados = pagina.elementos;
      _guardarPagina(pagina);
    } on ApiException catch (e) {
      if (numero != _busqueda) return;
      await _tratarError(e);
    } finally {
      if (numero == _busqueda) {
        _cargando = false;
        _avisar();
      }
    }
    await necesidades;
  }

  /// Next page, when the user reaches the end of the list.
  Future<void> cargarMas() async {
    final token = _auth.sesion?.token;
    if (token == null || !_hayMas || _cargando || _cargandoMas) return;
    final numero = _busqueda;
    _cargandoMas = true;
    _avisar();
    try {
      final pagina = await pedirPagina(token, _filtros, _pagina + 1);
      if (numero != _busqueda) return;
      _resultados = [..._resultados, ...pagina.elementos];
      _guardarPagina(pagina);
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

  void _guardarPagina(PaginaDe<T> pagina) {
    _total = pagina.total;
    _pagina = pagina.pagina;
    _hayMas = pagina.hayMas;
  }

  Future<void> _cargarNecesidades() async {
    final token = _auth.sesion?.token;
    if (token == null || _necesidades.isNotEmpty || _cargandoNecesidades) return;
    _cargandoNecesidades = true;
    try {
      _necesidades = await pedirNecesidades(token);
      _avisar();
    } on ApiException {
      // Without the list the chips are not shown; the search still works, and the next one tries again
    } finally {
      _cargandoNecesidades = false;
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
