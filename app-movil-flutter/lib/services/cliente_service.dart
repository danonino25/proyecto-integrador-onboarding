import '../models/catalogos.dart';
import 'api_client.dart';

/// Onboarding de clientes: catálogos, cálculo de CURP/RFC, registro, expediente y contraseña.
/// Mismos endpoints que usa la Web (sin @PathVariable: los datos viajan en el cuerpo).
class ClienteService {
  final ApiClient _api = ApiClient.instancia;
  static Catalogos? _cache;

  Future<Catalogos> catalogos() async {
    if (_cache != null) return _cache!;
    final resultados = await Future.wait([_api.get('/api/catalogos'), _api.get('/api/catalogos/paises')]);
    _cache = Catalogos.fromJson(resultados[0]['datos'], resultados[1]['datos'] as List);
    return _cache!;
  }

  Future<InfoCodigoPostal> codigoPostal(String cp) async {
    final r = await _api.post('/api/catalogos/codigo-postal', {'codigoPostal': cp});
    return InfoCodigoPostal.fromJson(r['datos']);
  }

  Future<Map<String, dynamic>> calcularCurp(Map<String, dynamic> datos) async {
    final r = await _api.post('/api/catalogos/curp', datos);
    return Map<String, dynamic>.from(r['datos']);
  }

  /// Registro: crea cliente, domicilio, cuenta bancaria ACTIVA y usuario de acceso.
  Future<Map<String, dynamic>> registrar(Map<String, dynamic> datos) async {
    final r = await _api.post('/api/clientes', datos);
    return Map<String, dynamic>.from(r['datos']);
  }

  Future<Map<String, dynamic>> consultar(int idCliente) async {
    final r = await _api.post('/api/clientes/consultar', {'id': idCliente});
    return Map<String, dynamic>.from(r['datos']);
  }

  Future<String> cambiarPassword(int idUsuario, String actual, String nueva, String confirmar) async {
    final r = await _api.put('/api/usuarios/password', {
      'id': idUsuario,
      'passwordActual': actual,
      'passwordNueva': nueva,
      'confirmarPassword': confirmar,
    });
    return r['mensaje'] ?? 'Contraseña actualizada';
  }
}
