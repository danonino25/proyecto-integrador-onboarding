import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import '../config/api_config.dart';
import '../models/api_exception.dart';

/// Cliente HTTP único. Todos los endpoints son POST con cuerpo JSON
/// (regla del proyecto: sin @PathVariable ni @RequestParam).
class ApiClient {
  ApiClient._();
  static final ApiClient instancia = ApiClient._();

  String? token;

  /// Se invoca cuando el backend responde 401 con un token: la sesión fue cerrada o expiró.
  void Function(String mensaje)? alCerrarseSesion;

  Future<Map<String, dynamic>> post(String ruta, [Map<String, dynamic> cuerpo = const {}]) =>
      llamar('POST', ruta, cuerpo);

  Future<Map<String, dynamic>> get(String ruta) => llamar('GET', ruta);

  Future<Map<String, dynamic>> put(String ruta, Map<String, dynamic> cuerpo) => llamar('PUT', ruta, cuerpo);

  Future<Map<String, dynamic>> llamar(String metodo, String ruta, [Map<String, dynamic>? cuerpo]) async {
    final headers = {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
    };
    final tokenUsado = token;
    if (tokenUsado != null) headers['Authorization'] = 'Bearer $tokenUsado';

    http.Response res;
    try {
      final uri = Uri.parse('${ApiConfig.baseUrl}$ruta');
      final cuerpoJson = jsonEncode(cuerpo ?? const {});
      final peticion = switch (metodo) {
        'GET' => http.get(uri, headers: headers),
        'PUT' => http.put(uri, headers: headers, body: cuerpoJson),
        'DELETE' => http.delete(uri, headers: headers, body: cuerpoJson),
        _ => http.post(uri, headers: headers, body: cuerpoJson),
      };
      res = await peticion.timeout(ApiConfig.timeout);
    } on TimeoutException {
      throw const ApiException(
        status: 0,
        codigo: -1,
        errorDeRed: true,
        mensaje:
            'El servidor tardó demasiado en responder. Puede estar iniciándose: inténtalo de nuevo en unos segundos.',
      );
    } catch (_) {
      throw ApiException(
        status: 0,
        codigo: -1,
        errorDeRed: true,
        mensaje:
            'No fue posible comunicarse con el servidor (${ApiConfig.baseUrl}). Revisa tu conexión.',
      );
    }

    Map<String, dynamic> json = {};
    try {
      final decodificado = jsonDecode(utf8.decode(res.bodyBytes));
      if (decodificado is Map<String, dynamic>) json = decodificado;
    } catch (_) {
      /* respuesta sin cuerpo JSON */
    }

    if (res.statusCode == 401 && tokenUsado != null) {
      token = null;
      alCerrarseSesion?.call(json['mensaje'] ?? 'Tu sesión ya no está activa.');
    }
    if (res.statusCode < 200 || res.statusCode >= 300) {
      throw ApiException(
        status: res.statusCode,
        codigo: (json['codigo'] as num?)?.toInt() ?? 1,
        mensaje: json['mensaje'] ?? 'Error ${res.statusCode}',
        datos: json['datos'],
      );
    }
    return json;
  }

  /// Despierta el backend al abrir la app para que el login ya lo encuentre listo (errores ignorados).
  static void despertarServidor() {
    http.get(Uri.parse('${ApiConfig.baseUrl}/img/datos.svg')).timeout(ApiConfig.timeout).catchError((_) => http.Response('', 0));
  }

  /// Convierte rutas relativas (/img/...) en URL absolutas del backend.
  static String? urlImagen(String? url) {
    if (url == null || url.isEmpty) return null;
    return url.startsWith('http') ? url : '${ApiConfig.baseUrl}$url';
  }
}
