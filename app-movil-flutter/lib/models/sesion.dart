/// Respuesta de /api/auth/login y /api/auth/forzar-cierre-sesion.
class DesafioOtp {
  final String idDesafio;
  final String destino;
  final int expiraEnSegundos;
  final int intentosPermitidos;
  final bool cerraraSesionPrevia;
  final String? otpDemo;

  /// false cuando el servidor ya abrió la sesión: el correo se verificó al registrarse y no se pide código.
  final bool requiere2fa;
  final LoginResultado? sesion;

  DesafioOtp.fromJson(Map<String, dynamic> j)
    : idDesafio = j['idDesafio'] ?? '',
      destino = j['destino'] ?? '',
      expiraEnSegundos = (j['expiraEnSegundos'] as num?)?.toInt() ?? 300,
      intentosPermitidos = (j['intentosPermitidos'] as num?)?.toInt() ?? 3,
      cerraraSesionPrevia = j['cerraraSesionPrevia'] == true,
      otpDemo = j['otpDemo'],
      requiere2fa = j['requiere2fa'] != false,
      sesion = j['sesion'] is Map ? LoginResultado.fromJson(Map<String, dynamic>.from(j['sesion'])) : null;
}

/// Datos (HTTP 409) cuando ya existe una sesión abierta en otro dispositivo.
class SesionActiva {
  final String plataformaActiva;
  final DateTime? fechaInicio;
  final String mensaje;

  SesionActiva.fromJson(Map<String, dynamic> j, this.mensaje)
    : plataformaActiva = j['plataformaActiva'] ?? 'WEB',
      fechaInicio = DateTime.tryParse(j['fechaInicio'] ?? '');
}

class Cuenta {
  final String numeroCuenta;
  final double saldo;
  final bool activa;

  Cuenta.fromJson(Map<String, dynamic> j)
    : numeroCuenta = j['numeroCuenta'],
      saldo = (j['saldo'] as num).toDouble(),
      activa = j['activa'] == true;

  String get terminacion => numeroCuenta.length > 4
      ? numeroCuenta.substring(numeroCuenta.length - 4)
      : numeroCuenta;
}

class Perfil {
  final int idUsuario;
  final int? idCliente;
  final String rol;
  final String nombre;
  final String email;
  final String plataforma;
  final DateTime? inicioSesion;
  final List<Cuenta> cuentas;

  Perfil.fromJson(Map<String, dynamic> j)
    : idUsuario = (j['idUsuario'] as num).toInt(),
      idCliente = (j['idCliente'] as num?)?.toInt(),
      rol = j['rol'] ?? 'CLIENTE',
      nombre = j['nombre'] ?? '',
      email = j['email'] ?? '',
      plataforma = j['plataforma'] ?? 'MOVIL',
      inicioSesion = DateTime.tryParse(j['inicioSesion'] ?? ''),
      cuentas = ((j['cuentas'] as List?) ?? [])
          .map((c) => Cuenta.fromJson(c))
          .toList();

  List<Cuenta> get cuentasActivas => cuentas.where((c) => c.activa).toList();
  Cuenta? get cuentaPrincipal => cuentasActivas.isNotEmpty
      ? cuentasActivas.first
      : (cuentas.isNotEmpty ? cuentas.first : null);
}

/// Respuesta de /api/auth/verificar-2fa.
class LoginResultado {
  final String token;
  final int sesionesCerradas;
  final Perfil perfil;

  LoginResultado.fromJson(Map<String, dynamic> j)
    : token = j['token'],
      sesionesCerradas = (j['sesionesCerradas'] as num?)?.toInt() ?? 0,
      perfil = Perfil.fromJson(j['perfil']);
}
