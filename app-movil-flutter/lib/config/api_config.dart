import 'package:flutter/foundation.dart';

/// URL del backend Spring Boot.
///
/// - Emulador Android: http://10.0.2.2:8080 (alias del localhost de la PC).
/// - Web / iOS Simulator: http://localhost:8080.
/// - Celular físico: pasa la IP de tu PC en la red local, por ejemplo
///   `flutter run --dart-define=API_URL=http://192.168.1.50:8080`
class ApiConfig {
  static const String _definida = String.fromEnvironment('API_URL');

  static String get baseUrl {
    if (_definida.isNotEmpty) return _definida;
    if (kIsWeb) return 'http://localhost:8080';
    if (defaultTargetPlatform == TargetPlatform.android)
      return 'http://10.0.2.2:8080';
    return 'http://localhost:8080';
  }

  /// El backend en el plan gratuito de Render se apaga tras ~15 min sin uso y tarda hasta ~1 min en despertar.
  static const Duration timeout = Duration(seconds: 90);

  /// Cada cuánto se verifica que la sesión siga activa (sesión única Web/Móvil).
  static const Duration intervaloSesion = Duration(seconds: 10);

  static const String plataforma = 'MOVIL';
}
