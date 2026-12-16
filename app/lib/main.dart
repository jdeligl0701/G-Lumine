import 'package:material_ui/material_ui.dart';

import 'data/api_client.dart';
import 'data/auth_api.dart';
import 'data/receta_api.dart';
import 'data/sesion_storage.dart';
import 'logic/auth_controller.dart';
import 'ui/screens/inicio_screen.dart';
import 'ui/screens/login_screen.dart';
import 'ui/tema.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  final cliente = ApiClient();
  final auth = AuthController(api: AuthApi(cliente), storage: SecureSesionStorage())..iniciar();
  runApp(GLumineApp(auth: auth, recetaApi: RecetaApi(cliente)));
}

class GLumineApp extends StatelessWidget {
  const GLumineApp({super.key, required this.auth, required this.recetaApi});

  final AuthController auth;
  final RecetaApi recetaApi;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'G-Lumine',
      debugShowCheckedModeBanner: false,
      theme: temaGLumine(),
      home: AuthGate(auth: auth, recetaApi: recetaApi),
    );
  }
}

/// Shows the login when there is no session and the home screen when there is one.
class AuthGate extends StatefulWidget {
  const AuthGate({super.key, required this.auth, required this.recetaApi});

  final AuthController auth;
  final RecetaApi recetaApi;

  @override
  State<AuthGate> createState() => _AuthGateState();
}

class _AuthGateState extends State<AuthGate> {
  @override
  void initState() {
    super.initState();
    widget.auth.addListener(_alCambiarSesion);
  }

  @override
  void dispose() {
    widget.auth.removeListener(_alCambiarSesion);
    super.dispose();
  }

  /// When the session ends (log out or expired token), closes the screens opened on top,
  /// such as Recetas, so the login is what remains visible.
  void _alCambiarSesion() {
    if (!widget.auth.haySesion && mounted) {
      Navigator.of(context).popUntil((ruta) => ruta.isFirst);
    }
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.auth,
      builder: (context, _) {
        if (widget.auth.cargando) {
          return const Scaffold(
            body: Center(child: CircularProgressIndicator(semanticsLabel: 'Cargando')),
          );
        }
        return widget.auth.haySesion
            ? InicioScreen(auth: widget.auth, recetaApi: widget.recetaApi)
            : LoginScreen(auth: widget.auth);
      },
    );
  }
}
