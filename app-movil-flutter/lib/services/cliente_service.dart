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

  static Map<String, DocumentoLegal>? _legales;

  /// Términos y condiciones y aviso de privacidad vigentes.
  Future<Map<String, DocumentoLegal>> legales() async {
    if (_legales != null) return _legales!;
    final r = await _api.get('/api/catalogos/legales');
    final d = Map<String, dynamic>.from(r['datos']);
    _legales = {for (final e in d.entries) e.key: DocumentoLegal.fromJson(Map<String, dynamic>.from(e.value))};
    return _legales!;
  }

  /// Envía un código de 6 dígitos al correo (valida formato, dominio real y que no esté registrado).
  Future<({Map<String, dynamic> datos, String mensaje})> verificarCorreo(String correo, String nombre) async {
    final r = await _api.post('/api/clientes/verificar-correo', {'correo': correo, 'nombre': nombre});
    return (datos: Map<String, dynamic>.from(r['datos']), mensaje: (r['mensaje'] ?? '').toString());
  }

  /// Confirma el código; devuelve el comprobante (idVerificacion) que exige el registro.
  Future<String> confirmarCorreo(String idVerificacion, String codigo) async {
    final r = await _api.post('/api/clientes/confirmar-correo', {'idVerificacion': idVerificacion, 'codigo': codigo});
    return r['datos']['idVerificacion'].toString();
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
