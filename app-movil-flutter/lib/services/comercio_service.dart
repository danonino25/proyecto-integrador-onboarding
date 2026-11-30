import '../models/api_exception.dart';
import '../models/producto.dart';
import '../models/transaccion.dart';
import 'api_client.dart';

/// Catálogo, compras (sendTx) e historial. Mismos endpoints que usa la Web.
class ComercioService {
  final ApiClient _api = ApiClient.instancia;

  Future<Catalogo> catalogo({
    String categoria = '',
    String busqueda = '',
  }) async {
    final r = await _api.post('/api/productos/catalogo', {
      'categoria': categoria,
      'busqueda': busqueda,
    });
    return Catalogo.fromJson(r['datos']);
  }

  /// Envía la compra. Los rechazos de negocio (PIN, saldo, etc.) se devuelven como RECHAZADA
  /// y la falta de red como ERROR_COMUNICACION; los errores de validación por campo se relanzan.
  Future<ResultadoCompra> comprar({
    required Producto producto,
    required String numeroCuenta,
    required String pin,
    required String telefono,
    required String referencia,
    required double monto,
  }) async {
    try {
      final r = await _api.post('/api/pagos/sendTx', {
        'numeroCuenta': numeroCuenta,
        'pin': pin,
        'idProducto': producto.idProducto,
        'idServicio': producto.idServicio,
        'telefono': telefono,
        'referencia': referencia,
        'montoPago': monto,
        'unidad': 'APP_MOVIL',
      });
      return ResultadoCompra.fromJson(r['datos'], r['mensaje'] ?? '');
    } on ApiException catch (e) {
      if (e.errorDeRed || e.status == 503) {
        return ResultadoCompra(
          estado: EstadoTransaccion.errorComunicacion,
          mensaje: e.mensaje,
        );
      }
      if (e.sesionInvalida || e.erroresPorCampo.isNotEmpty) rethrow;
      return ResultadoCompra(
        estado: EstadoTransaccion.rechazada,
        mensaje: e.mensaje,
      );
    }
  }

  Future<PaginaHistorial> historial({
    int pagina = 0,
    int tamanoPagina = 10,
  }) async {
    final r = await _api.post('/api/pagos/historial', {
      'pagina': pagina,
      'tamanoPagina': tamanoPagina,
    });
    return PaginaHistorial.fromJson(r['datos']);
  }
}
