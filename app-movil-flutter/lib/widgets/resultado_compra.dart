import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../models/transaccion.dart';
import '../utils/formato.dart';

/// Muestra el estado de la compra: Exitosa, Rechazada, Pendiente o Error de comunicación.
class ResultadoCompraView extends StatelessWidget {
  final ResultadoCompra resultado;
  final VoidCallback onListo;
  final VoidCallback onReintentar;

  const ResultadoCompraView({
    super.key,
    required this.resultado,
    required this.onListo,
    required this.onReintentar,
  });

  static const _extra = {
    EstadoTransaccion.pendiente: 'El procesador aún no confirma la operación. La verificaremos automáticamente; si se aplica, aparecerá en tu historial y se descontará de tu saldo.',
    EstadoTransaccion.rechazada: 'No se realizó ningún cargo a tu cuenta.',
    EstadoTransaccion.errorComunicacion: 'No se realizó ningún cargo a tu cuenta. Inténtalo de nuevo en unos minutos.',
  };

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    final (titulo, icono, color) = switch (resultado.estado) {
      EstadoTransaccion.exitosa => (
        'Compra exitosa',
        Icons.check_circle,
        Colors.green.shade600,
      ),
      EstadoTransaccion.rechazada => (
        'Compra rechazada',
        Icons.cancel,
        esquema.error,
      ),
      EstadoTransaccion.pendiente => (
        'Compra pendiente',
        Icons.schedule,
        Colors.amber.shade800,
      ),
      EstadoTransaccion.errorComunicacion => (
        'Error de comunicación',
        Icons.wifi_off,
        Colors.blueGrey,
      ),
    };
    final r = resultado;

    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 560),
        child: ListView(
          padding: const EdgeInsets.all(24),
          children: [
            Icon(icono, size: 72, color: color),
            const SizedBox(height: 12),
            Text(
              titulo,
              textAlign: TextAlign.center,
              style: Theme.of(context).textTheme.headlineSmall
                  ?.copyWith(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: 8),
            Text(r.mensaje, textAlign: TextAlign.center),
            if (r.codigoRespuesta != null) ...[
              const SizedBox(height: 10),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                decoration: BoxDecoration(color: color.withValues(alpha: .08), borderRadius: BorderRadius.circular(12),
                    border: Border.all(color: color.withValues(alpha: .35))),
                child: Column(children: [
                  const Text('Respuesta de Gestopago', style: TextStyle(fontSize: 12, color: Colors.black54)),
                  const SizedBox(height: 2),
                  Text('CODIGO ${r.codigoRespuesta} · NUM_AUTORIZACION ${r.numeroAutorizacion ?? '-1'}',
                      textAlign: TextAlign.center, style: const TextStyle(fontFamily: 'monospace', fontWeight: FontWeight.w700)),
                ]),
              ),
            ],
            const SizedBox(height: 6),
            const Text('Te enviamos a tu correo el ticket de este intento con la respuesta de Gestopago.',
                textAlign: TextAlign.center, style: TextStyle(fontSize: 12, color: Colors.black54)),
            if (r.codigoCanje != null) ...[
              const SizedBox(height: 16),
              Card(
                color: Colors.green.shade50,
                child: ListTile(
                  leading: const Icon(Icons.redeem),
                  title: const Text('Tu código'),
                  subtitle: SelectableText(
                    r.codigoCanje!,
                    style: const TextStyle(
                      fontSize: 22,
                      fontWeight: FontWeight.w800,
                      letterSpacing: 2,
                    ),
                  ),
                  trailing: IconButton(
                    tooltip: 'Copiar código',
                    icon: const Icon(Icons.copy),
                    onPressed: () {
                      Clipboard.setData(ClipboardData(text: r.codigoCanje!));
                      ScaffoldMessenger.of(context).showSnackBar(
                        const SnackBar(content: Text('Código copiado')),
                      );
                    },
                  ),
                ),
              ),
            ],
            const SizedBox(height: 16),
            if (r.upc != null)
              Card(
                child: Padding(
                  padding: const EdgeInsets.symmetric(vertical: 8),
                  child: Column(
                    children: [
                      _fila('Producto', r.producto),
                      _fila('Importe', dinero(r.monto)),
                      if ((r.comision ?? 0) > 0)
                        _fila('Comisión', dinero(r.comision)),
                      _fila('Referencia', r.referencia),
                      _fila('UPC', r.upc),
                      if (r.idTxGestopago != null)
                        _fila('ID de transacción', r.idTxGestopago),
                      _fila('Saldo restante', dinero(r.saldoRestante)),
                    ],
                  ),
                ),
              ),
            if (r.instrucciones != null)
              Padding(
                padding: const EdgeInsets.only(top: 8),
                child: Text(
                  r.instrucciones!,
                  style: TextStyle(
                    color: esquema.onSurfaceVariant,
                    fontSize: 13,
                  ),
                ),
              ),
            if (_extra[r.estado] != null)
              Padding(
                padding: const EdgeInsets.only(top: 12),
                child: Text(
                  _extra[r.estado]!,
                  textAlign: TextAlign.center,
                  style: TextStyle(color: esquema.onSurfaceVariant),
                ),
              ),
            const SizedBox(height: 24),
            FilledButton(
              onPressed: onListo,
              style: FilledButton.styleFrom(
                minimumSize: const Size.fromHeight(52),
              ),
              child: const Text('Listo'),
            ),
            if (r.estado == EstadoTransaccion.rechazada ||
                r.estado == EstadoTransaccion.errorComunicacion)
              TextButton(
                onPressed: onReintentar,
                child: const Text('Intentar de nuevo'),
              ),
          ],
        ),
      ),
    );
  }

  Widget _fila(String etiqueta, String? valor) => ListTile(
    dense: true,
    title: Text(etiqueta),
    trailing: Text(
      valor ?? '—',
      style: const TextStyle(fontWeight: FontWeight.w600),
    ),
  );
}
