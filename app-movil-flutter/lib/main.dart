import 'package:flutter/material.dart';

import 'screens/home_screen.dart';
import 'screens/login_screen.dart';
import 'services/sesion_controller.dart';

final GlobalKey<NavigatorState> navegadorRaiz = GlobalKey<NavigatorState>();

void main() => runApp(const PagoFacilApp());

class PagoFacilApp extends StatelessWidget {
  const PagoFacilApp({super.key});

  @override
  Widget build(BuildContext context) {
    final sesion = SesionController.instancia;
    return MaterialApp(
      title: 'PagoFácil',
      debugShowCheckedModeBanner: false,
      navigatorKey: navegadorRaiz,
      theme: ThemeData(
        useMaterial3: true,
        colorSchemeSeed: const Color(0xFF4F46E5),
        inputDecorationTheme: const InputDecorationTheme(border: OutlineInputBorder()),
      ),
      home: ListenableBuilder(
        listenable: sesion,
        builder: (context, _) {
          // Si la sesión se cierra (logout o inicio en la Web), se regresa a la raíz.
          if (!sesion.autenticado) {
            WidgetsBinding.instance.addPostFrameCallback(
                (_) => navegadorRaiz.currentState?.popUntil((r) => r.isFirst));
          }
          return sesion.autenticado ? const HomeScreen() : LoginScreen(aviso: sesion.aviso);
        },
      ),
    );
  }
}
