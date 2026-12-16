import 'package:material_ui/material_ui.dart';

import '../../data/alimento_api.dart';
import '../../data/receta_api.dart';
import '../../logic/auth_controller.dart';
import 'alimentos_screen.dart';
import 'recetas_screen.dart';

/// Home screen: greets the user, opens the sections and lets them log out (CU-18).
/// The insulin section will be added here (#12).
class InicioScreen extends StatelessWidget {
  const InicioScreen({super.key, required this.auth, required this.recetaApi, required this.alimentoApi});

  final AuthController auth;
  final RecetaApi recetaApi;
  final AlimentoApi alimentoApi;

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
              const SizedBox(height: 24),
              Card(
                clipBehavior: Clip.antiAlias,
                child: ListTile(
                  contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                  leading: const Icon(Icons.menu_book_outlined, size: 32),
                  title: const Text('Recetas'),
                  subtitle: const Text('Busca recetas según tu alimentación'),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: () => Navigator.of(context).push(MaterialPageRoute<void>(
                    builder: (_) => RecetasScreen(api: recetaApi, auth: auth),
                  )),
                ),
              ),
              const SizedBox(height: 12),
              Card(
                clipBehavior: Clip.antiAlias,
                child: ListTile(
                  contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                  leading: const Icon(Icons.local_grocery_store_outlined, size: 32),
                  title: const Text('Alimentos'),
                  subtitle: const Text('Consulta los hidratos y las etiquetas de un alimento'),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: () => Navigator.of(context).push(MaterialPageRoute<void>(
                    builder: (_) => AlimentosScreen(api: alimentoApi, auth: auth),
                  )),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
