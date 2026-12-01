import 'package:flutter/material.dart';

import '../services/sesion_controller.dart';
import '../widgets/vidrio.dart';
import 'catalogo_screen.dart';
import 'historial_screen.dart';
import 'inicio_screen.dart';
import 'perfil_screen.dart';

/// Estructura principal: encabezado con avatar + contenido + barra inferior de vidrio
/// con el botón central elevado (Catálogo · Inicio · Historial), como en el frame de referencia.
class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _indice = 1; // Inicio
  final _historialKey = GlobalKey<HistorialScreenState>();
  final _inicioKey = GlobalKey<InicioScreenState>();

  Future<void> _confirmarSalida() async {
    final salir = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        icon: const Icon(Icons.logout, color: Paleta.primario),
        title: const Text('¿Cerrar sesión?'),
        content: const Text(
          'Tendrás que verificar tu identidad de nuevo para entrar.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Cerrar sesión'),
          ),
        ],
      ),
    );
    if (salir == true) await SesionController.instancia.cerrarSesion();
  }

  void _cambiar(int i) {
    setState(() => _indice = i);
    if (i == 1) _inicioKey.currentState?.cargar();
    if (i == 2) _historialKey.currentState?.cargar();
  }

  @override
  Widget build(BuildContext context) {
    final sesion = SesionController.instancia;
    final perfil = sesion.perfil!;
    if (perfil.rol == 'EJECUTIVO') return _avisoEjecutivo(perfil.nombre);

    return Scaffold(
      extendBody: true,
      body: SafeArea(
        bottom: false,
        child: Column(
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 10, 16, 6),
              child: Row(
                children: [
                  AvatarIniciales(nombre: perfil.nombre),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          perfil.nombre,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(
                            fontSize: 17,
                            fontWeight: FontWeight.w700,
                            color: Paleta.texto,
                          ),
                        ),
                        Text(
                          perfil.email,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(
                            fontSize: 12,
                            color: Paleta.sutil,
                          ),
                        ),
                      ],
                    ),
                  ),
                  PopupMenuButton<String>(
                    tooltip: 'Menú de la cuenta',
                    position: PopupMenuPosition.under,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(18),
                    ),
                    color: Colors.white.withValues(alpha: .95),
                    onSelected: (v) {
                      if (v == 'salir') _confirmarSalida();
                      if (v == 'perfil') {
                        Navigator.of(context).push(MaterialPageRoute(builder: (_) => const PerfilScreen()));
                      }
                    },
                    itemBuilder: (_) => [
                      const PopupMenuItem(
                        enabled: false,
                        child: Text('Sesión activa en la app móvil'),
                      ),
                      const PopupMenuItem(
                        value: 'perfil',
                        child: ListTile(
                          leading: Icon(Icons.badge_outlined),
                          title: Text('Mi perfil'),
                        ),
                      ),
                      const PopupMenuItem(
                        value: 'salir',
                        child: ListTile(
                          leading: Icon(Icons.logout),
                          title: Text('Cerrar sesión'),
                        ),
                      ),
                    ],
                    child: const IgnorePointer(
                      child: BotonRedondo(
                        icono: Icons.menu_rounded,
                        onPressed: null,
                        tooltip: 'Menú',
                      ),
                    ),
                  ),
                ],
              ),
            ),
            Expanded(
              child: IndexedStack(
                index: _indice,
                children: [
                  CatalogoScreen(
                    onCompra: () {
                      sesion.refrescar();
                      _inicioKey.currentState?.cargar();
                      _historialKey.currentState?.cargar();
                    },
                  ),
                  InicioScreen(key: _inicioKey, onIrA: _cambiar),
                  HistorialScreen(key: _historialKey),
                ],
              ),
            ),
          ],
        ),
      ),
      bottomNavigationBar: _BarraInferior(indice: _indice, onCambiar: _cambiar),
    );
  }
}

extension on _HomeScreenState {
  /// El rol EJECUTIVO administra clientes desde el panel Web; la app es para clientes.
  Widget _avisoEjecutivo(String nombre) => Scaffold(
    body: SafeArea(
      child: Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Vidrio(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const IconoCuadro(Icons.admin_panel_settings_outlined),
                const SizedBox(height: 14),
                Text('Hola, $nombre', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
                const SizedBox(height: 8),
                const Text(
                  'Tu cuenta es de ejecutivo. La administración de clientes (alta, consultas, actualización y baja) '
                  'está disponible en el panel Web.',
                  textAlign: TextAlign.center,
                  style: TextStyle(color: Paleta.sutil),
                ),
                const SizedBox(height: 18),
                FilledButton.icon(
                  onPressed: _confirmarSalida,
                  icon: const Icon(Icons.logout),
                  label: const Text('Cerrar sesión'),
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
}

class _BarraInferior extends StatelessWidget {
  final int indice;
  final ValueChanged<int> onCambiar;
  const _BarraInferior({required this.indice, required this.onCambiar});

  static const _items = [
    (Icons.storefront_outlined, Icons.storefront, 'Catálogo'),
    (Icons.person_outline, Icons.person, 'Inicio'),
    (Icons.receipt_long_outlined, Icons.receipt_long, 'Historial'),
  ];

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      top: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(14, 0, 14, 12),
        child: SizedBox(
          height: 96,
          child: Stack(
            alignment: Alignment.bottomCenter,
            clipBehavior: Clip.none,
            children: [
              Vidrio(
                padding: EdgeInsets.zero,
                radio: 30,
                opacidad: .65,
                child: SizedBox(
                  height: 70,
                  child: Row(
                    children: [
                      for (var i = 0; i < _items.length; i++)
                        Expanded(
                          child: i == 1
                              ? const SizedBox()
                              : Semantics(
                                  label: _items[i].$3,
                                  selected: indice == i,
                                  button: true,
                                  child: IconButton(
                                    tooltip: _items[i].$3,
                                    iconSize: 28,
                                    onPressed: () => onCambiar(i),
                                    icon: Icon(
                                      indice == i ? _items[i].$2 : _items[i].$1,
                                      color: indice == i
                                          ? Paleta.primarioOscuro
                                          : const Color(0xFF8FB3B1),
                                    ),
                                  ),
                                ),
                        ),
                    ],
                  ),
                ),
              ),
              // Botón central elevado
              Positioned(
                top: 0,
                child: Semantics(
                  label: 'Inicio',
                  selected: indice == 1,
                  button: true,
                  child: GestureDetector(
                    onTap: () => onCambiar(1),
                    child: Container(
                      width: 64,
                      height: 64,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        gradient: indice == 1 ? Paleta.degradadoBoton : null,
                        color: indice == 1 ? null : Colors.white,
                        boxShadow: [
                          BoxShadow(
                            color: const Color(0xFF1E6865)
                                .withValues(alpha: .28),
                            blurRadius: 20,
                            offset: const Offset(0, 8),
                          ),
                        ],
                      ),
                      child: Icon(
                        Icons.person_outline,
                        size: 30,
                        color: indice == 1
                            ? Colors.white
                            : Paleta.primarioOscuro,
                      ),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
