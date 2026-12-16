import 'package:material_ui/material_ui.dart';

import '../../logic/auth_controller.dart';

/// Home screen. For now it only greets the user and lets them log out (CU-18);
/// the insulin and recipe sections will be added here (#12, #15).
class InicioScreen extends StatelessWidget {
  const InicioScreen({super.key, required this.auth});

  final AuthController auth;

  Future<void> _confirmarCerrarSesion(BuildContext context) async {
    final confirmado = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('¿Cerrar sesión?'),
        content: const Text('Tendrás que volver a escribir tu correo y tu contraseña para entrar.'),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(context).pop(true),
            child: const Text('Cerrar sesión'),
          ),
        ],
      ),
    );
    if (confirmado ?? false) await auth.cerrarSesion();
  }

  @override
  Widget build(BuildContext context) {
    final nombre = auth.usuario?.nombre ?? '';
    return Scaffold(
      appBar: AppBar(
        title: const Text('G-Lumine'),
        actions: [
          IconButton(
            icon: const Icon(Icons.logout),
            tooltip: 'Cerrar sesión',
            onPressed: () => _confirmarCerrarSesion(context),
          ),
        ],
      ),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Semantics(
                header: true,
                child: Text('Hola, $nombre', style: Theme.of(context).textTheme.headlineSmall),
              ),
              const SizedBox(height: 8),
              const Text('Aquí podrás registrar tu insulina y consultar alimentos y recetas.'),
            ],
          ),
        ),
      ),
    );
  }
}
