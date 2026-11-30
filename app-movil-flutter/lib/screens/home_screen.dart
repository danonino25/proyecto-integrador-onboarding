import 'package:flutter/material.dart';

import '../services/sesion_controller.dart';
import '../utils/formato.dart';
import 'catalogo_screen.dart';
import 'historial_screen.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _indice = 0;
  final _historialKey = GlobalKey<HistorialScreenState>();

  Future<void> _confirmarSalida() async {
    final salir = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('¿Cerrar sesión?'),
        content: const Text('Tendrás que verificar tu identidad de nuevo para entrar.'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancelar')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Cerrar sesión')),
        ],
      ),
    );
    if (salir == true) await SesionController.instancia.cerrarSesion();
  }

  @override
  Widget build(BuildContext context) {
    final sesion = SesionController.instancia;
    final perfil = sesion.perfil!;
    final cuenta = perfil.cuentaPrincipal;

    return Scaffold(
      appBar: AppBar(
        titleSpacing: 16,
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Hola, ${perfil.nombre.split(' ').first}', style: const TextStyle(fontWeight: FontWeight.w700)),
            if (cuenta != null)
              Text('Saldo ****${cuenta.terminacion}: ${dinero(cuenta.saldo)}',
                  style: Theme.of(context).textTheme.bodySmall),
          ],
        ),
        actions: [
          const Padding(
            padding: EdgeInsets.only(right: 4),
            child: Chip(label: Text('MÓVIL'), visualDensity: VisualDensity.compact),
          ),
          IconButton(tooltip: 'Cerrar sesión', icon: const Icon(Icons.logout), onPressed: _confirmarSalida),
        ],
      ),
      body: IndexedStack(
        index: _indice,
        children: [
          CatalogoScreen(onCompra: () {
            sesion.refrescar();
            _historialKey.currentState?.cargar();
          }),
          HistorialScreen(key: _historialKey),
        ],
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _indice,
        onDestinationSelected: (i) {
          setState(() => _indice = i);
          if (i == 1) _historialKey.currentState?.cargar();
        },
        destinations: const [
          NavigationDestination(icon: Icon(Icons.storefront_outlined), selectedIcon: Icon(Icons.storefront), label: 'Catálogo'),
          NavigationDestination(icon: Icon(Icons.receipt_long_outlined), selectedIcon: Icon(Icons.receipt_long), label: 'Historial'),
        ],
      ),
    );
  }
}
