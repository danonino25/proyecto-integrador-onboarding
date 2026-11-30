/// Error devuelto por el backend con el formato GenericResponse { codigo, mensaje, datos }.
class ApiException implements Exception {
  final int status;
  final int codigo;
  final String mensaje;
  final dynamic datos;

  /// true cuando no hubo respuesta del servidor (sin red, timeout, servidor caído).
  final bool errorDeRed;

  const ApiException({
    required this.status,
    required this.codigo,
    required this.mensaje,
    this.datos,
    this.errorDeRed = false,
  });

  bool get sesionActivaEnOtroDispositivo => status == 409 && codigo == 2;
  bool get sesionInvalida => status == 401;

  /// Errores de Bean Validation: mapa campo -> mensaje.
  Map<String, String> get erroresPorCampo => datos is Map
      ? (datos as Map).map((k, v) => MapEntry(k.toString(), v.toString()))
      : const {};

  @override
  String toString() => mensaje;
}
