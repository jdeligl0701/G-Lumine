import 'package:material_ui/material_ui.dart';

import 'data/auth_api.dart';
import 'data/sesion_storage.dart';
import 'logic/auth_controller.dart';
import 'ui/screens/inicio_screen.dart';
import 'ui/screens/login_screen.dart';
import 'ui/tema.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  final auth = AuthController(api: AuthApi(), storage: SecureSesionStorage())..iniciar();
  runApp(GLumineApp(auth: auth));
}

class GLumineApp extends StatelessWidget {
  const GLumineApp({super.key, required this.auth});

  final AuthController auth;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'G-Lumine',
      debugShowCheckedModeBanner: false,
      theme: temaGLumine(),
      home: AuthGate(auth: auth),
    );
  }
}

/// Shows the login when there is no session and the home screen when there is one.
class AuthGate extends StatelessWidget {
  const AuthGate({super.key, required this.auth});

  final AuthController auth;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: auth,
      builder: (context, _) {
        if (auth.cargando) {
          return const Scaffold(
            body: Center(child: CircularProgressIndicator(semanticsLabel: 'Cargando')),
          );
        }
        return auth.haySesion ? InicioScreen(auth: auth) : LoginScreen(auth: auth);
      },
    );
  }
}
