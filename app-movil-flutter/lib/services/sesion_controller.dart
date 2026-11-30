import 'dart:async';

import 'package:flutter/foundation.dart';

import '../config/api_config.dart';
import '../models/sesion.dart';
import 'api_client.dart';
import 'auth_service.dart';

/// Estado global de la sesión. La raíz de la app escucha este controlador para
/// mostrar Login o Home, y cada [ApiConfig.intervaloSesion] se verifica con el backend
/// que la sesión siga activa (si se inició sesión en la Web, aquí se detecta el cierre).
class SesionController extends ChangeNotifier {
  SesionController._() {
    ApiClient.instancia.alCerrarseSesion = (mensaje) =>
        _terminar(aviso: mensaje);
  }
  static final SesionController instancia = SesionController._();

  final AuthService _auth = AuthService();
  Perfil? perfil;
  String? aviso;
  Timer? _vigilancia;

  bool get autenticado => perfil != null;

  void iniciar(LoginResultado login) {
    ApiClient.instancia.token = login.token;
    perfil = login.perfil;
    aviso = null;
    _vigilancia?.cancel();
    _vigilancia = Timer.periodic(ApiConfig.intervaloSesion, (_) => refrescar());
    notifyListeners();
  }

  /// Actualiza perfil y saldo; si el backend responde 401, ApiClient dispara el cierre.
  Future<void> refrescar() async {
    if (!autenticado) return;
    try {
      perfil = await _auth.sesionActual();
      notifyListeners();
    } catch (_) {
      /* 401 ya manejado por alCerrarseSesion; errores de red se ignoran */
    }
  }

  Future<void> cerrarSesion() async {
    try {
      await _auth.logout();
    } catch (_) {}
    _terminar();
  }

  void _terminar({String? aviso}) {
    _vigilancia?.cancel();
    ApiClient.instancia.token = null;
    perfil = null;
    this.aviso = aviso;
    notifyListeners();
  }
}
