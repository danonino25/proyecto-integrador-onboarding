import 'package:flutter/material.dart';

import '../models/api_exception.dart';
import '../models/transaccion.dart';
import '../services/comercio_service.dart';
import '../utils/formato.dart';
import '../widgets/estado_vacio.dart';
import '../widgets/graficas.dart';
import '../widgets/vidrio.dart';
import 'inicio_screen.dart';

/// Historial de compras exitosas (Web y Móvil) del usuario de la sesión.
class HistorialScreen extends StatefulWidget {
  const HistorialScreen({super.key});

  @override
  State<HistorialScreen> createState() => HistorialScreenState();
}

class HistorialScreenState extends State<HistorialScreen> {
  static const _tamano = 20;
  final _servicio = ComercioService();
  final List<TransaccionHistorial> _items = [];
  int _pagina = 0;
  int _totalPaginas = 0;
  bool _cargando = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    cargar();
  }

  Future<void> cargar() => _cargarPagina(0);

  Future<void> _cargarPagina(int pagina) async {
    if (_cargando) return;
    setState(() {
      _cargando = true;
      _error = null;
    });
    try {
      final r = await _servicio.historial(
        pagina: pagina,
        tamanoPagina: _tamano,
      );
      if (!mounted) return;
      setState(() {
        if (pagina == 0) _items.clear();
        _items.addAll(r.transacciones);
        _pagina = r.pagina;
        _totalPaginas = r.totalPaginas;
      });
    } on ApiException catch (e) {
      if (mounted && !e.sesionInvalida) setState(() => _error = e.mensaje);
    } finally {
      if (mounted) setState(() => _cargando = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_cargando && _items.isEmpty)
      return const Center(child: CircularProgressIndicator());
    if (_error != null && _items.isEmpty) {
      return EstadoVacio(
        icono: Icons.cloud_off,
        titulo: 'No se pudo cargar el historial',
        detalle: _error!,
        accion: 'Reintentar',
        onAccion: cargar,
      );
    }
    if (_items.isEmpty) {
      return RefreshIndicator(
        onRefresh: cargar,
        child: ListView(
          children: const [
            SizedBox(height: 120),
            EstadoVacio(
              icono: Icons.receipt_long,
              titulo: 'Aún no tienes compras exitosas',
              detalle: 'Cuando compres algo en el catálogo, aparecerá aquí.',
            ),
          ],
        ),
      );
    }

    final hayMas = _pagina + 1 < _totalPaginas;
    return RefreshIndicator(
      onRefresh: cargar,
      child: ListView.separated(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 120),
        itemCount: _items.length + 1 + (hayMas ? 1 : 0),
        separatorBuilder: (_, _) => const SizedBox(height: 8),
        itemBuilder: (context, indice) {
          if (indice == 0) return _ResumenGasto(items: _items);
          final i = indice - 1;
          if (i == _items.length) {
            return Center(
              child: TextButton(
                onPressed: _cargando ? null : () => _cargarPagina(_pagina + 1),
                child: Text(_cargando ? 'Cargando…' : 'Ver más'),
              ),
            );
          }
          final t = _items[i];
          return Card(
            margin: EdgeInsets.zero,
            clipBehavior: Clip.antiAlias,
            child: ExpansionTile(
              leading: IconoCuadro(iconoCategoria(t.categoria), claro: true),
              shape: const Border(),
              title: Text(
                t.producto,
                style: const TextStyle(fontWeight: FontWeight.w600),
              ),
              subtitle: Text(fechaHora(t.fechaHora)),
              trailing: Text(
                dinero(t.totalCargado ?? t.importe),
                style: const TextStyle(fontWeight: FontWeight.w700),
              ),
              childrenPadding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
              children: [
                _dato('Categoría', t.categoria),
                _dato('Importe', dinero(t.importe)),
                if ((t.comision ?? 0) > 0)
                  _dato('Comisión', dinero(t.comision)),
                _dato('Referencia', t.referencia),
                _dato('UPC', t.upc),
                _dato('ID de transacción', t.idTxGestopago ?? '—'),
                _dato('Autorización', t.numeroAutorizacion ?? '—'),
                if (t.codigoCanje != null)
                  _dato('Código de canje', t.codigoCanje!),
                _dato('Hora local', t.horaLocal),
                _dato('Canal', t.plataforma == 'WEB' ? 'Web' : 'Móvil'),
                if (t.instrucciones != null)
                  Padding(
                    padding: const EdgeInsets.only(top: 6),
                    child: Text(
                      t.instrucciones!,
                      style: const TextStyle(fontSize: 12),
                    ),
                  ),
              ],
            ),
          );
        },
      ),
    );
  }

  Widget _dato(String k, String v) => Padding(
    padding: const EdgeInsets.symmetric(vertical: 3),
    child: Row(
      children: [
        Expanded(child: Text(k)),
        SelectableText(
          v,
          style: const TextStyle(
            fontWeight: FontWeight.w600,
            fontFamily: 'monospace',
          ),
        ),
      ],
    ),
  );
}

/// Dona de gasto total + barras por categoría (3a pantalla del frame).
class _ResumenGasto extends StatelessWidget {
  final List<TransaccionHistorial> items;
  const _ResumenGasto({required this.items});

  static const _colores = [
    Color(0xFF3AAEA7),
    Color(0xFF6FCFC8),
    Color(0xFF4F9FB8),
    Color(0xFFA6E3DD),
  ];

  @override
  Widget build(BuildContext context) {
    final porCategoria = <String, double>{};
    for (final t in items) {
      porCategoria[t.categoria] =
          (porCategoria[t.categoria] ?? 0) + (t.totalCargado ?? t.importe);
    }
    final top = porCategoria.entries.toList()
      ..sort((a, b) => b.value.compareTo(a.value));
    final seleccion = Map.fromEntries(top.take(4));
    final maximo = seleccion.values.isEmpty ? 1.0 : seleccion.values.first;

    return Padding(
      padding: const EdgeInsets.only(bottom: 8),
      child: Vidrio(
        child: Column(
          children: [
            GraficaDona(valores: seleccion, colores: _colores),
            const SizedBox(height: 18),
            const Text(
              'Gasto por categoría',
              style: TextStyle(fontWeight: FontWeight.w800, fontSize: 16),
            ),
            const SizedBox(height: 6),
            for (final (i, e) in seleccion.entries.indexed)
              BarraCategoria(
                nombre: e.key,
                valor: e.value,
                maximo: maximo,
                color: _colores[i % _colores.length],
              ),
          ],
        ),
      ),
    );
  }
}
