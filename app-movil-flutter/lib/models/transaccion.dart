/// Estados que puede devolver /api/pagos/sendTx.
enum EstadoTransaccion { exitosa, rechazada, pendiente, errorComunicacion }

EstadoTransaccion estadoDesdeTexto(String? s) => switch (s) {
      'EXITOSA' => EstadoTransaccion.exitosa,
      'PENDIENTE' => EstadoTransaccion.pendiente,
      'RECHAZADA' => EstadoTransaccion.rechazada,
      _ => EstadoTransaccion.errorComunicacion,
    };

double? _num(dynamic v) => (v as num?)?.toDouble();

/// Resultado de una compra (respuesta de sendTx o error controlado).
class ResultadoCompra {
  final EstadoTransaccion estado;
  final String mensaje;
  final String? producto;
  final double? monto;
  final double? comision;
  final String? referencia;
  final String? upc;
  final String? horaLocal;
  final String? idTxGestopago;
  final String? numeroAutorizacion;
  final String? codigoCanje;
  final String? instrucciones;
  final String? codigoRespuesta;
  final double? saldoRestante;
  final String procesador;

  const ResultadoCompra({
    required this.estado,
    required this.mensaje,
    this.producto,
    this.monto,
    this.comision,
    this.referencia,
    this.upc,
    this.horaLocal,
    this.idTxGestopago,
    this.numeroAutorizacion,
    this.codigoCanje,
    this.instrucciones,
    this.codigoRespuesta,
    this.saldoRestante,
    this.procesador = 'INTERNO',
  });

  factory ResultadoCompra.fromJson(Map<String, dynamic> j, String mensaje) => ResultadoCompra(
        estado: estadoDesdeTexto(j['estadoTransaccion']),
        mensaje: j['mensajeProveedor'] ?? mensaje,
        producto: j['producto'],
        monto: _num(j['montoPago']),
        comision: _num(j['comision']),
        referencia: j['referencia'],
        upc: j['upc'],
        horaLocal: j['horaLocal'],
        idTxGestopago: j['idTxGestopago'],
        numeroAutorizacion: j['numeroAutorizacion'],
        codigoCanje: j['codigoCanje'],
        instrucciones: j['instrucciones'],
        codigoRespuesta: j['codigoRespuesta'],
        saldoRestante: _num(j['saldoRestante']),
        procesador: j['procesador'] ?? 'INTERNO',
      );
}

/// Renglón del historial de compras exitosas.
class TransaccionHistorial {
  final int idTransaccion;
  final DateTime fechaHora;
  final String horaLocal;
  final String producto;
  final String categoria;
  final double importe;
  final double? comision;
  final double? totalCargado;
  final String referencia;
  final String telefono;
  final String upc;
  final String? idTxGestopago;
  final String? numeroAutorizacion;
  final String? codigoCanje;
  final String? instrucciones;
  final String plataforma;
  final String procesador;

  TransaccionHistorial.fromJson(Map<String, dynamic> j)
      : idTransaccion = (j['idTransaccion'] as num).toInt(),
        fechaHora = DateTime.parse(j['fechaHora']),
        horaLocal = j['horaLocal'] ?? '',
        producto = j['producto'] ?? '',
        categoria = j['categoria'] ?? '',
        importe = (j['importe'] as num).toDouble(),
        comision = _num(j['comision']),
        totalCargado = _num(j['totalCargado']),
        referencia = j['referencia'] ?? '',
        telefono = j['telefono'] ?? '',
        upc = j['upc'] ?? '',
        idTxGestopago = j['idTxGestopago'],
        numeroAutorizacion = j['numeroAutorizacion'],
        codigoCanje = j['codigoCanje'],
        instrucciones = j['instrucciones'],
        plataforma = j['plataforma'] ?? '',
        procesador = j['procesador'] ?? 'INTERNO';
}

class PaginaHistorial {
  final int pagina;
  final int totalPaginas;
  final int totalElementos;
  final List<TransaccionHistorial> transacciones;

  PaginaHistorial.fromJson(Map<String, dynamic> j)
      : pagina = (j['pagina'] as num).toInt(),
        totalPaginas = (j['totalPaginas'] as num).toInt(),
        totalElementos = (j['totalElementos'] as num).toInt(),
        transacciones = ((j['transacciones'] as List?) ?? []).map((t) => TransaccionHistorial.fromJson(t)).toList();
}
