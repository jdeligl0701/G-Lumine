import 'package:material_ui/material_ui.dart';

/// Password field with a button to show or hide what is written.
class CampoContrasena extends StatefulWidget {
  const CampoContrasena({
    super.key,
    required this.controller,
    required this.etiqueta,
    required this.validator,
    this.errorServidor,
    this.ayuda,
    this.autofillHints,
    this.textInputAction = TextInputAction.done,
    this.onFieldSubmitted,
  });

  final TextEditingController controller;
  final String etiqueta;
  final FormFieldValidator<String> validator;
  final String? errorServidor;

  /// Hint under the field, for example the minimum length. It is hidden while there is an error.
  final String? ayuda;
  final Iterable<String>? autofillHints;
  final TextInputAction textInputAction;
  final ValueChanged<String>? onFieldSubmitted;

  @override
  State<CampoContrasena> createState() => _CampoContrasenaState();
}

class _CampoContrasenaState extends State<CampoContrasena> {
  bool _oculta = true;

  @override
  Widget build(BuildContext context) {
    return TextFormField(
      controller: widget.controller,
      obscureText: _oculta,
      enableSuggestions: false,
      autocorrect: false,
      autofillHints: widget.autofillHints,
      textInputAction: widget.textInputAction,
      onFieldSubmitted: widget.onFieldSubmitted,
      validator: widget.validator,
      decoration: InputDecoration(
        labelText: widget.etiqueta,
        errorText: widget.errorServidor,
        errorMaxLines: 2,
        helperText: widget.ayuda,
        helperMaxLines: 2,
        prefixIcon: const Icon(Icons.lock_outline),
        suffixIcon: IconButton(
          icon: Icon(_oculta ? Icons.visibility_outlined : Icons.visibility_off_outlined),
          // The tooltip is also what screen readers say (RNF-06)
          tooltip: _oculta ? 'Mostrar contraseña' : 'Ocultar contraseña',
          onPressed: () => setState(() => _oculta = !_oculta),
        ),
      ),
    );
  }
}
