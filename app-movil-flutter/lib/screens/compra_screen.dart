import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../models/api_exception.dart';
import '../models/producto.dart';
import '../models/transaccion.dart';
import '../services/comercio_service.dart';
import '../services/sesion_controller.dart';
import '../utils/formato.dart';
import '../widgets/producto_card.dart';
import '../widgets/resultado_compra.dart';

/// Flujo de compra conectado a POST /api/pagos/sendTx (motor de pagos interno o Gestopago según el backend).
class CompraScreen extends StatefulWidget {
  final Producto producto;
  const CompraScreen({super.key, required this.producto});

  @override
  State<CompraScreen> createState() => _CompraScreenState();
}

class _CompraScreenState extends State<CompraScreen> {
  final _form = GlobalKey<FormState>();
  final _telefono = TextEditingController();
  final _referencia = TextEditingController();
  late final _monto = TextEditingController(
    text: widget.producto.montoFijo
        ? widget.producto.precio!.toStringAsFixed(2)
        : '',
  );
  final _pin = TextEditingController();
  final _servicio = ComercioService();
  String? _cuenta;
  bool _enviando = false;
  bool _huboExito = false;
  Map<String, String> _erroresServidor = {};
  ResultadoCompra? _resultado;

  @override
  void initState() {
    super.initState();
    final activas = SesionController.instancia.perfil?.cuentasActivas ?? [];
    _cuenta = activas.isNotEmpty ? activas.first.numeroCuenta : null;
  }

  @override
  void dispose() {
    for (final c in [_telefono, _referencia, _monto, _pin]) {
      c.dispose();
    }
    super.dispose();
  }

  double get _total =>
      (double.tryParse(_monto.text) ?? 0) + widget.producto.comisionAplicable;

  /// Confirmación antes de una operación importante.
  Future<bool> _confirmar() async {
    final p = widget.producto;
    final destino = p.pideReferencia
        ? 'Referencia ${_referencia.text.trim()}'
        : p.esCanjeable
        ? 'Código digital (se mostrará al terminar)'
        : 'Número ${_telefono.text}';
    final ok = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        icon: const Icon(Icons.shopping_cart_checkout),
        title: const Text('Confirma tu compra'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            _filaResumen('Producto', p.nombre),
            _filaResumen('Destino', destino),
            _filaResumen('Importe', dinero(double.tryParse(_monto.text))),
            if (p.comisionAplicable > 0)
              _filaResumen('Comisión', dinero(p.comisionAplicable)),
            const Divider(),
            _filaResumen('Total a cargar', dinero(_total), destacado: true),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Editar'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Confirmar y pagar'),
          ),
        ],
      ),
    );
    return ok == true;
  }

  Widget _filaResumen(String k, String v, {bool destacado = false}) => Padding(
    padding: const EdgeInsets.symmetric(vertical: 4),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Expanded(child: Text(k)),
        Flexible(
          child: Text(
            v,
            textAlign: TextAlign.end,
            style: TextStyle(
              fontWeight: destacado ? FontWeight.w800 : FontWeight.w600,
              fontSize: destacado ? 16 : null,
            ),
          ),
        ),
      ],
    ),
  );

  Future<void> _pagar() async {
    setState(() => _erroresServidor = {});
    if (!_form.currentState!.validate()) return;
    if (!await _confirmar()) return;
    setState(() => _enviando = true);
    final p = widget.producto;
    try {
      final r = await _servicio.comprar(
        producto: p,
        numeroCuenta: _cuenta!,
        pin: _pin.text,
        telefono: _telefono.text,
        referencia: p.pideReferencia ? _referencia.text.trim() : _telefono.text,
        monto: double.parse(_monto.text),
      );
      setState(() {
        _resultado = r;
        if (r.estado == EstadoTransaccion.exitosa) _huboExito = true;
      });
    } on ApiException catch (e) {
      if (!e.sesionInvalida) {
        setState(() => _erroresServidor = e.erroresPorCampo);
        _form.currentState!.validate();
      }
    } finally {
      _pin.clear();
      if (mounted) setState(() => _enviando = false);
    }
  }

  String? _validarMonto(String? v) {
    final p = widget.producto;
    final monto = double.tryParse(v ?? '');
    if (monto == null) return 'Escribe un importe válido';
    if (!p.montoFijo &&
        ((p.montoMinimo != null && monto < p.montoMinimo!) ||
            (p.montoMaximo != null && monto > p.montoMaximo!))) {
      return 'Debe estar entre ${dinero(p.montoMinimo)} y ${dinero(p.montoMaximo)}';
    }
    return _erroresServidor['montoPago'];
  }

  @override
  Widget build(BuildContext context) {
    final p = widget.producto;
    final cuentas = SesionController.instancia.perfil?.cuentasActivas ?? [];
    final esquema = Theme.of(context).colorScheme;

    return PopScope(
      canPop: !_enviando,
      child: Scaffold(
        appBar: AppBar(
          title: Text(p.nombre, overflow: TextOverflow.ellipsis),
          leading: BackButton(
            onPressed: _enviando
                ? null
                : () => Navigator.of(context).pop(_huboExito),
          ),
        ),
        body: _resultado != null
            ? ResultadoCompraView(
                resultado: _resultado!,
                onListo: () => Navigator.of(context).pop(_huboExito),
                onReintentar: () => setState(() => _resultado = null),
              )
            : Form(
                key: _form,
                child: Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 560),
                    child: ListView(
                      padding: const EdgeInsets.all(20),
                      children: [
                        Row(
                          children: [
                            Container(
                              width: 64,
                              height: 64,
                              padding: const EdgeInsets.all(6),
                              decoration: BoxDecoration(
                                border: Border.all(
                                  color: esquema.outlineVariant,
                                ),
                                borderRadius: BorderRadius.circular(12),
                              ),
                              child: ImagenProducto(url: p.urlImagen),
                            ),
                            const SizedBox(width: 14),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    p.nombre,
                                    style: Theme.of(context)
                                        .textTheme
                                        .titleMedium
                                        ?.copyWith(fontWeight: FontWeight.w700),
                                  ),
                                  Text(
                                    '${p.servicio} · ${p.categoria}',
                                    style: TextStyle(
                                      color: esquema.onSurfaceVariant,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ],
                        ),
                        if (p.descripcion.isNotEmpty) ...[
                          const SizedBox(height: 12),
                          Container(
                            padding: const EdgeInsets.all(12),
                            decoration: BoxDecoration(
                              color: esquema.surfaceContainerLow,
                              borderRadius: BorderRadius.circular(12),
                            ),
                            child: Text(
                              p.descripcion,
                              style: TextStyle(
                                color: esquema.onSurfaceVariant,
                                fontSize: 13,
                              ),
                            ),
                          ),
                        ],
                        const SizedBox(height: 20),
                        DropdownButtonFormField<String>(
                          initialValue: _cuenta,
                          decoration: const InputDecoration(
                            labelText: 'Cuenta de cargo',
                          ),
                          items: [
                            for (final c in cuentas)
                              DropdownMenuItem(
                                value: c.numeroCuenta,
                                child: Text(
                                  '****${c.terminacion} · ${dinero(c.saldo)}',
                                ),
                              ),
                          ],
                          onChanged: (v) => setState(() => _cuenta = v),
                          validator: (v) =>
                              v == null ? 'No tienes una cuenta activa' : null,
                        ),
                        const SizedBox(height: 16),
                        TextFormField(
                          controller: _telefono,
                          keyboardType: TextInputType.phone,
                          maxLength: 10,
                          inputFormatters: [
                            FilteringTextInputFormatter.digitsOnly,
                          ],
                          decoration: InputDecoration(
                            labelText: p.pideReferencia || p.esCanjeable
                                ? 'Tu teléfono de contacto'
                                : 'Número a recargar',
                            prefixIcon: const Icon(Icons.phone_iphone),
                          ),
                          validator: (v) => (v == null || v.length != 10)
                              ? 'Escribe un teléfono de 10 dígitos'
                              : _erroresServidor['telefono'],
                        ),
                        if (p.pideReferencia) ...[
                          const SizedBox(height: 8),
                          TextFormField(
                            controller: _referencia,
                            maxLength: 100,
                            decoration: const InputDecoration(
                              labelText: 'Referencia del recibo',
                              prefixIcon: Icon(Icons.qr_code_2),
                            ),
                            validator: (v) => (v == null || v.trim().isEmpty)
                                ? 'Escribe la referencia que aparece en tu recibo'
                                : _erroresServidor['referencia'],
                          ),
                        ],
                        const SizedBox(height: 8),
                        TextFormField(
                          controller: _monto,
                          readOnly: p.montoFijo,
                          keyboardType: const TextInputType.numberWithOptions(
                            decimal: true,
                          ),
                          decoration: InputDecoration(
                            labelText: 'Importe',
                            prefixText: '\$ ',
                            helperText: p.montoFijo
                                ? 'Precio fijo'
                                : 'Entre ${dinero(p.montoMinimo)} y ${dinero(p.montoMaximo)}'
                                      '${p.comisionAplicable > 0 ? ' · + ${dinero(p.comisionAplicable)} de comisión' : ''}',
                          ),
                          validator: _validarMonto,
                          onChanged: (_) => setState(() {}),
                        ),
                        const SizedBox(height: 16),
                        TextFormField(
                          controller: _pin,
                          obscureText: true,
                          maxLength: 4,
                          keyboardType: TextInputType.number,
                          inputFormatters: [
                            FilteringTextInputFormatter.digitsOnly,
                          ],
                          decoration: const InputDecoration(
                            labelText: 'PIN de la cuenta',
                            prefixIcon: Icon(Icons.password),
                          ),
                          validator: (v) => (v == null || v.length != 4)
                              ? 'El PIN tiene 4 dígitos'
                              : _erroresServidor['pin'],
                        ),
                        const SizedBox(height: 16),
                        FilledButton.icon(
                          onPressed: _enviando ? null : _pagar,
                          style: FilledButton.styleFrom(
                            minimumSize: const Size.fromHeight(54),
                          ),
                          icon: _enviando
                              ? const SizedBox(
                                  width: 20,
                                  height: 20,
                                  child: CircularProgressIndicator(
                                    strokeWidth: 2.5,
                                  ),
                                )
                              : const Icon(Icons.lock_outline),
                          label: Text(
                            _enviando
                                ? 'Procesando pago…'
                                : 'Revisar y pagar ${dinero(_total)}',
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
      ),
    );
  }
}
