import 'package:material_ui/material_ui.dart';

import '../../data/api_exception.dart';
import '../../logic/auth_controller.dart';
import '../../logic/validadores.dart';
import '../widgets/cabecera_glumine.dart';
import '../widgets/campo_contrasena.dart';
import '../widgets/mensaje_error.dart';
import 'registro_screen.dart';

/// CU-02. Log in with email and password.
class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key, required this.auth});

  final AuthController auth;

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _formulario = GlobalKey<FormState>();
  final _email = TextEditingController();
  final _password = TextEditingController();

  bool _enviando = false;
  String? _error;
  Map<String, String> _erroresCampos = const {};

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _entrar() async {
    setState(() {
      _error = null;
      _erroresCampos = const {};
    });
    if (!_formulario.currentState!.validate()) return;

    setState(() => _enviando = true);
    try {
      await widget.auth.iniciarSesion(_email.text, _password.text);
      // AuthGate shows the home screen when the session starts
    } on ApiException catch (e) {
      // 4a: wrong data, the message does not say which field failed. 4b: no connection.
      if (mounted) {
        setState(() {
          _error = e.mensaje;
          _erroresCampos = e.errores;
        });
      }
    } finally {
      if (mounted) setState(() => _enviando = false);
    }
  }

  void _irARegistro() {
    Navigator.of(context).push(
      MaterialPageRoute<void>(builder: (_) => RegistroScreen(auth: widget.auth)),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: AutofillGroup(
                child: Form(
                  key: _formulario,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      const CabeceraGLumine(titulo: 'Iniciar sesión'),
                      const SizedBox(height: 24),
                      if (_error != null) ...[
                        MensajeError(_error!),
                        const SizedBox(height: 16),
                      ],
                      TextFormField(
                        controller: _email,
                        keyboardType: TextInputType.emailAddress,
                        autocorrect: false,
                        autofillHints: const [AutofillHints.email],
                        textInputAction: TextInputAction.next,
                        validator: validarEmail,
                        decoration: InputDecoration(
                          labelText: 'Correo electrónico',
                          prefixIcon: const Icon(Icons.mail_outline),
                          errorText: _erroresCampos['email'],
                        ),
                      ),
                      const SizedBox(height: 16),
                      CampoContrasena(
                        controller: _password,
                        etiqueta: 'Contraseña',
                        validator: validarPasswordLogin,
                        errorServidor: _erroresCampos['password'],
                        autofillHints: const [AutofillHints.password],
                        onFieldSubmitted: (_) => _enviando ? null : _entrar(),
                      ),
                      const SizedBox(height: 24),
                      FilledButton(
                        onPressed: _enviando ? null : _entrar,
                        child: _enviando
                            ? const SizedBox.square(
                                dimension: 22,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2.5,
                                  semanticsLabel: 'Entrando',
                                ),
                              )
                            : const Text('Entrar'),
                      ),
                      const SizedBox(height: 16),
                      Wrap(
                        alignment: WrapAlignment.center,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        children: [
                          const Text('¿No tienes cuenta?'),
                          TextButton(
                            onPressed: _enviando ? null : _irARegistro,
                            child: const Text('Crear cuenta'),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
