import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';

import 'screens/home_screen.dart';
import 'screens/login_screen.dart';
import 'services/api_client.dart';
import 'services/sesion_controller.dart';
import 'widgets/vidrio.dart';

final GlobalKey<NavigatorState> navegadorRaiz = GlobalKey<NavigatorState>();

void main() {
  ApiClient.despertarServidor(); // el backend gratuito de Render puede estar dormido
  runApp(const PagoFacilApp());
}

class PagoFacilApp extends StatelessWidget {
  const PagoFacilApp({super.key});

  ThemeData _tema() {
    final esquema = ColorScheme.fromSeed(
      seedColor: Paleta.primario,
      primary: Paleta.primario,
      surface: Colors.white,
    );
    final bordeCampo = OutlineInputBorder(
      borderRadius: BorderRadius.circular(16),
      borderSide: BorderSide(color: Colors.white.withValues(alpha: .9)),
    );
    return ThemeData(
      useMaterial3: true,
      colorScheme: esquema,
      scaffoldBackgroundColor: Colors.transparent,
      appBarTheme: const AppBarTheme(
        backgroundColor: Colors.transparent,
        surfaceTintColor: Colors.transparent,
        foregroundColor: Paleta.texto,
        elevation: 0,
        centerTitle: true,
        titleTextStyle: TextStyle(
          color: Paleta.texto,
          fontSize: 18,
          fontWeight: FontWeight.w800,
        ),
      ),
      textTheme: ThemeData.light().textTheme.apply(
        bodyColor: Paleta.texto,
        displayColor: Paleta.texto,
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: Colors.white.withValues(alpha: .8),
        border: bordeCampo,
        enabledBorder: bordeCampo,
        focusedBorder: bordeCampo.copyWith(
          borderSide: const BorderSide(color: Paleta.primario, width: 2),
        ),
        contentPadding: const EdgeInsets.symmetric(
          horizontal: 16,
          vertical: 16,
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          shape: const StadiumBorder(),
          textStyle: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(shape: const StadiumBorder()),
      ),
      cardTheme: CardThemeData(
        color: Colors.white.withValues(alpha: .62),
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(22),
          side: const BorderSide(color: Colors.white),
        ),
      ),
      chipTheme: ChipThemeData(
        backgroundColor: Colors.white.withValues(alpha: .6),
        selectedColor: Paleta.primario,
        labelStyle: const TextStyle(color: Paleta.texto),
        secondaryLabelStyle: const TextStyle(color: Colors.white),
        side: const BorderSide(color: Colors.white),
        shape: const StadiumBorder(),
        showCheckmark: false,
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: Colors.white.withValues(alpha: .94),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(28)),
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        backgroundColor: Paleta.primarioOscuro,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      ),
      // La transición por defecto pinta un fondo opaco (blanco) y tapa el fondo menta;
      // esta solo desliza y desvanece la pantalla, dejando ver el degradado.
      pageTransitionsTheme: PageTransitionsTheme(
        builders: {
          for (final p in TargetPlatform.values) p: const FadeUpwardsPageTransitionsBuilder(),
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final sesion = SesionController.instancia;
    return MaterialApp(
      title: 'PagoFácil',
      debugShowCheckedModeBanner: false,
      // Español de México: calendario, formatos de fecha (dd/mm/aaaa) y textos de Material.
      locale: const Locale('es', 'MX'),
      supportedLocales: const [Locale('es', 'MX'), Locale('es'), Locale('en')],
      localizationsDelegates: GlobalMaterialLocalizations.delegates,
      navigatorKey: navegadorRaiz,
      theme: _tema(),
      // Fondo menta con círculos difuminados detrás de todas las pantallas.
      builder: (context, child) => FondoMenta(child: child ?? const SizedBox()),
      home: ListenableBuilder(
        listenable: sesion,
        builder: (context, _) {
          // Si la sesión se cierra (logout o inicio en la Web), se regresa a la raíz.
          if (!sesion.autenticado) {
            WidgetsBinding.instance.addPostFrameCallback(
              (_) => navegadorRaiz.currentState?.popUntil((r) => r.isFirst),
            );
          }
          return sesion.autenticado
              ? const HomeScreen()
              : LoginScreen(aviso: sesion.aviso);
        },
      ),
    );
  }
}
