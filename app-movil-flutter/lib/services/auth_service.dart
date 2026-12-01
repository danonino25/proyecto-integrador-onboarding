import '../config/api_config.dart';
import '../models/sesion.dart';
import 'api_client.dart';

class AuthService {
  final ApiClient _api = ApiClient.instancia;

  /// Paso 1. Lanza ApiException con status 409 si hay sesión activa en otro dispositivo.
  Future<DesafioOtp> login(String usuario, String password) async {
    final r = await _api.post('/api/auth/login', {
      'usuario': usuario,
      'password': password,
      'plataforma': ApiConfig.plataforma,
      'forzarCierre': false,
    });
    return DesafioOtp.fromJson(r['datos']);
  }

  /// Paso 1-bis: el usuario confirmó cerrar la sesión del otro dispositivo.
  Future<DesafioOtp> forzarCierreSesion(String usuario, String password) async {
    final r = await _api.post('/api/auth/forzar-cierre-sesion', {
      'usuario': usuario,
      'password': password,
      'plataforma': ApiConfig.plataforma,
    });
    return DesafioOtp.fromJson(r['datos']);
  }

  /// Paso 2: el OTP se valida en el servidor y regresa el JWT.
  Future<LoginResultado> verificar2fa(String idDesafio, String codigo) async {
    final r = await _api.post('/api/auth/verificar-2fa', {
      'idDesafio': idDesafio,
      'codigo': codigo,
    });
    return LoginResultado.fromJson(r['datos']);
  }

  Future<Perfil> sesionActual() async {
    final r = await _api.post('/api/auth/sesion');
    return Perfil.fromJson(r['datos']);
  }

  Future<void> logout() => _api.post('/api/auth/logout');
}
