import 'package:material_ui/material_ui.dart';

import '../../data/api_exception.dart';
import '../../logic/auth_controller.dart';
import '../../logic/validadores.dart';
import '../widgets/cabecera_glumine.dart';
import '../widgets/campo_contrasena.dart';
import '../widgets/mensaje_error.dart';

/// CU-01. Create an account with name, email and password.
class RegistroScreen extends StatefulWidget {
  const RegistroScreen({super.key, required this.auth});

  final AuthController auth;

  @override
  State<RegistroScreen> createState() => _RegistroScreenState();
}

class _RegistroScreenState extends State<RegistroScreen> {
  final _formulario = GlobalKey<FormState>();
  final _nombre = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  final _repetir = TextEditingController();

  bool _enviando = false;
  String? _error;
  Map<String, String> _erroresCampos = const {};

  @override
  void dispose() {
    _nombre.dispose();
    _email.dispose();
    _password.dispose();
    _repetir.dispose();
    super.dispose();
  }

  String? _validarRepetir(String? valor) {
    if ((valor ?? '').isEmpty) return 'Repite la contraseña';
    if (valor != _password.text) return 'Las contraseñas no coinciden';
    return null;
  }

  Future<void> _crearCuenta() async {
    setState(() {
      _error = null;
      _erroresCampos = const {};
    });
    if (!_formulario.currentState!.validate()) return;

    setState(() => _enviando = true);
    try {
      await widget.auth.registrar(_nombre.text, _email.text, _password.text);
      // Back to the first route: AuthGate now shows the home screen
      if (mounted) Navigator.of(context).popUntil((ruta) => ruta.isFirst);
    } on ApiException catch (e) {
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

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(),
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(24, 0, 24, 24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: AutofillGroup(
                child: Form(
                  key: _formulario,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      const CabeceraGLumine(titulo: 'Crear cuenta'),
                      const SizedBox(height: 24),
                      if (_error != null) ...[
                        MensajeError(_error!),
                        const SizedBox(height: 16),
                      ],
                      TextFormField(
                        controller: _nombre,
                        textCapitalization: TextCapitalization.words,
                        autofillHints: const [AutofillHints.name],
                        textInputAction: TextInputAction.next,
                        validator: validarNombre,
                        decoration: InputDecoration(
                          labelText: 'Nombre',
                          prefixIcon: const Icon(Icons.person_outline),
                          errorText: _erroresCampos['nombre'],
                        ),
                      ),
                      const SizedBox(height: 16),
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
                        validator: validarPasswordNueva,
                        errorServidor: _erroresCampos['password'],
                        autofillHints: const [AutofillHints.newPassword],
                        textInputAction: TextInputAction.next,
                      ),
                      Padding(
                        padding: const EdgeInsets.fromLTRB(12, 4, 12, 0),
                        child: Text(
                          'Al menos 8 caracteres.',
                          style: Theme.of(context).textTheme.bodySmall,
                        ),
                      ),
                      const SizedBox(height: 16),
                      CampoContrasena(
                        controller: _repetir,
                        etiqueta: 'Repetir contraseña',
                        validator: _validarRepetir,
                        autofillHints: const [AutofillHints.newPassword],
                        onFieldSubmitted: (_) => _enviando ? null : _crearCuenta(),
                      ),
                      const SizedBox(height: 24),
                      FilledButton(
                        onPressed: _enviando ? null : _crearCuenta,
                        child: _enviando
                            ? const SizedBox.square(
                                dimension: 22,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2.5,
                                  semanticsLabel: 'Creando la cuenta',
                                ),
                              )
                            : const Text('Crear cuenta'),
                      ),
                      const SizedBox(height: 16),
                      Wrap(
                        alignment: WrapAlignment.center,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        children: [
                          const Text('¿Ya tienes cuenta?'),
                          TextButton(
                            onPressed: _enviando ? null : () => Navigator.of(context).pop(),
                            child: const Text('Iniciar sesión'),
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
