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

  /// Registro: crea el usuario y su cuenta (saldo de prueba). Después se inicia sesión y se pide el 2FA.
  Future<void> registrar({
    required String nombre,
    required String email,
    required String telefono,
    required String password,
    required String pin,
  }) => _api.post('/api/usuarios/crear', {
    'nombre': nombre,
    'email': email,
    'telefono': telefono,
    'password': password,
    'pin': pin,
  });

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
