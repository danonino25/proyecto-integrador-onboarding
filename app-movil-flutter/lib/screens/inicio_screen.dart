import 'package:flutter/material.dart';

import '../models/api_exception.dart';
import '../models/transaccion.dart';
import '../services/comercio_service.dart';
import '../services/sesion_controller.dart';
import '../utils/formato.dart';
import '../widgets/graficas.dart';
import '../widgets/vidrio.dart';

/// Inicio (1a y 2a pantalla del frame): saldo, mini tarjetas, curva de gasto, tarjeta de cuenta y últimas compras.
class InicioScreen extends StatefulWidget {
  final ValueChanged<int> onIrA;
  const InicioScreen({super.key, required this.onIrA});

  @override
  State<InicioScreen> createState() => InicioScreenState();
}

class InicioScreenState extends State<InicioScreen> {
  final _servicio = ComercioService();
  List<TransaccionHistorial> _compras = [];
  int _total = 0;
  String? _error;

  @override
  void initState() {
    super.initState();
    cargar();
  }

  Future<void> cargar() async {
    try {
      final r = await _servicio.historial(tamanoPagina: 50);
      if (!mounted) return;
      setState(() {
        _compras = r.transacciones;
        _total = r.totalElementos;
        _error = null;
      });
    } on ApiException catch (e) {
      if (mounted && !e.sesionInvalida) setState(() => _error = e.mensaje);
    }
  }

  List<PuntoGrafica> get _puntos {
    final porDia = <String, double>{};
    final etiquetas = <String, String>{};
    for (final c in _compras) {
      final clave =
          '${c.fechaHora.year}-${c.fechaHora.month.toString().padLeft(2, '0')}-${c.fechaHora.day.toString().padLeft(2, '0')}';
      porDia[clave] = (porDia[clave] ?? 0) + (c.totalCargado ?? c.importe);
      etiquetas[clave] = '${c.fechaHora.day}/${c.fechaHora.month}';
    }
    if (porDia.length >= 2) {
      final claves = porDia.keys.toList()..sort();
      return [
        for (final k
            in claves.length > 7 ? claves.sublist(claves.length - 7) : claves)
          PuntoGrafica(etiquetas[k]!, porDia[k]!),
      ];
    }
    // Un solo día de compras: cada compra en orden cronológico.
    final orden = _compras.reversed.toList();
    final ultimas = orden.length > 7 ? orden.sublist(orden.length - 7) : orden;
    return [
      for (final c in ultimas)
        PuntoGrafica(
          '${c.fechaHora.hour.toString().padLeft(2, '0')}:${c.fechaHora.minute.toString().padLeft(2, '0')}',
          c.totalCargado ?? c.importe,
        ),
    ];
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: SesionController.instancia,
      builder: (context, _) {
        final perfil = SesionController.instancia.perfil;
        if (perfil == null) return const SizedBox();
        final cuenta = perfil.cuentaPrincipal;
        final gastado = _compras.fold(
          0.0,
          (s, c) => s + (c.totalCargado ?? c.importe),
        );

        return RefreshIndicator(
          onRefresh: () async {
            await SesionController.instancia.refrescar();
            await cargar();
          },
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 560),
              child: ListView(
                padding: const EdgeInsets.fromLTRB(16, 8, 16, 120),
                children: [
                  Vidrio(
                    child: Column(
                      children: [
                        const Text(
                          'Saldo disponible',
                          style: TextStyle(color: Paleta.sutil),
                        ),
                        const SizedBox(height: 4),
                        FittedBox(
                          child: Text(
                            dinero(cuenta?.saldo),
                            style: const TextStyle(
                              fontSize: 38,
                              fontWeight: FontWeight.w800,
                              color: Paleta.texto,
                              letterSpacing: -.5,
                            ),
                          ),
                        ),
                        Text(
                          'Cuenta ****${cuenta?.terminacion ?? ''}',
                          style: const TextStyle(
                            color: Paleta.sutil,
                            fontSize: 13,
                          ),
                        ),
                        const SizedBox(height: 16),
                        Row(
                          children: [
                            Expanded(
                              child: _Mini(
                                icono: Icons.south_west,
                                titulo: 'Total gastado',
                                valor: dinero(gastado),
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: _Mini(
                                icono: Icons.north_east,
                                titulo: 'Compras exitosas',
                                valor: '$_total',
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 18),
                        const Align(
                          alignment: Alignment.centerLeft,
                          child: Text(
                            'Tus compras recientes',
                            style: TextStyle(
                              fontWeight: FontWeight.w700,
                              color: Paleta.texto,
                            ),
                          ),
                        ),
                        const SizedBox(height: 8),
                        if (_error != null)
                          Text(
                            _error!,
                            style: TextStyle(
                              color: Theme.of(context).colorScheme.error,
                            ),
                          )
                        else
                          GraficaLinea(puntos: _puntos),
                      ],
                    ),
                  ),
                  const SizedBox(height: 16),
                  _TarjetaCuenta(
                    titular: perfil.nombre,
                    terminacion: cuenta?.terminacion ?? '0000',
                    activa: cuenta?.activa ?? false,
                  ),
                  const SizedBox(height: 16),
                  Vidrio(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 14,
                      vertical: 6,
                    ),
                    child: ListTile(
                      contentPadding: EdgeInsets.zero,
                      leading: const IconoCuadro(Icons.add),
                      title: const Text(
                        'Comprar un producto',
                        style: TextStyle(fontWeight: FontWeight.w700),
                      ),
                      subtitle: const Text(
                        'Recargas, paquetes, servicios y más',
                      ),
                      trailing: const Icon(
                        Icons.chevron_right,
                        color: Paleta.primarioOscuro,
                      ),
                      onTap: () => widget.onIrA(0),
                    ),
                  ),
                  const SizedBox(height: 16),
                  Vidrio(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            const Expanded(
                              child: Text(
                                'Últimas compras',
                                style: TextStyle(
                                  fontWeight: FontWeight.w700,
                                  fontSize: 16,
                                ),
                              ),
                            ),
                            TextButton(
                              onPressed: () => widget.onIrA(2),
                              child: const Text('Ver todo'),
                            ),
                          ],
                        ),
                        if (_compras.isEmpty)
                          const Padding(
                            padding: EdgeInsets.symmetric(vertical: 8),
                            child: Text(
                              'Aún no tienes compras exitosas.',
                              style: TextStyle(color: Paleta.sutil),
                            ),
                          )
                        else
                          for (final c in _compras.take(4))
                            ListTile(
                              contentPadding: EdgeInsets.zero,
                              leading: IconoCuadro(
                                iconoCategoria(c.categoria),
                                claro: true,
                              ),
                              title: Text(
                                c.producto,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                              subtitle: Text(
                                fechaHora(c.fechaHora),
                                style: const TextStyle(fontSize: 12),
                              ),
                              trailing: Text(
                                dinero(c.totalCargado ?? c.importe),
                                style: const TextStyle(
                                  fontWeight: FontWeight.w800,
                                ),
                              ),
                            ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }
}

IconData iconoCategoria(String categoria) {
  final c = categoria.toLowerCase();
  if (c.contains('servicio') || c.contains('agua') || c.contains('gobierno'))
    return Icons.bolt;
  if (c.contains('entreten') || c.contains('prepago'))
    return Icons.card_giftcard;
  if (c.contains('dato')) return Icons.wifi;
  return Icons.phone_iphone;
}

class _Mini extends StatelessWidget {
  final IconData icono;
  final String titulo;
  final String valor;
  const _Mini({required this.icono, required this.titulo, required this.valor});

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.all(12),
    decoration: BoxDecoration(
      color: Colors.white.withValues(alpha: .8),
      borderRadius: BorderRadius.circular(16),
      boxShadow: [
        BoxShadow(
          color: const Color(0xFF1E6865).withValues(alpha: .08),
          blurRadius: 12,
          offset: const Offset(0, 4),
        ),
      ],
    ),
    child: Row(
      children: [
        IconoCuadro(icono),
        const SizedBox(width: 10),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                titulo,
                style: const TextStyle(fontSize: 11, color: Paleta.sutil),
              ),
              FittedBox(
                fit: BoxFit.scaleDown,
                child: Text(
                  valor,
                  style: const TextStyle(
                    fontWeight: FontWeight.w800,
                    fontSize: 15,
                  ),
                ),
              ),
            ],
          ),
        ),
      ],
    ),
  );
}

/// Tarjeta teal con franjas diagonales (2a pantalla del frame).
class _TarjetaCuenta extends StatelessWidget {
  final String titular;
  final String terminacion;
  final bool activa;
  const _TarjetaCuenta({
    required this.titular,
    required this.terminacion,
    required this.activa,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      height: 180,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(22),
        gradient: const LinearGradient(
          colors: [Color(0xFF5CC9C2), Paleta.primario, Color(0xFF2B9A94)],
        ),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFF2B9A94).withValues(alpha: .35),
            blurRadius: 24,
            offset: const Offset(0, 10),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(22),
        child: Stack(
          children: [
            Positioned(
              right: 90,
              top: -60,
              child: Transform.rotate(
                angle: .42,
                child: Container(
                  width: 60,
                  height: 320,
                  color: Colors.white.withValues(alpha: .13),
                ),
              ),
            ),
            Positioned(
              right: 30,
              top: -60,
              child: Transform.rotate(
                angle: .42,
                child: Container(
                  width: 34,
                  height: 320,
                  color: Colors.white.withValues(alpha: .13),
                ),
              ),
            ),
            Padding(
              padding: const EdgeInsets.all(22),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Cuenta PagoFácil',
                    style: TextStyle(color: Colors.white70, fontSize: 12),
                  ),
                  const Spacer(),
                  Text(
                    '••••  ••••  $terminacion',
                    style: const TextStyle(
                      color: Colors.white,
                      fontSize: 22,
                      letterSpacing: 2,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  const Spacer(),
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.end,
                    children: [
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text(
                              'Titular',
                              style: TextStyle(
                                color: Colors.white70,
                                fontSize: 11,
                              ),
                            ),
                            Text(
                              titular,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                color: Colors.white,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ],
                        ),
                      ),
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          const Text(
                            'Estado',
                            style: TextStyle(
                              color: Colors.white70,
                              fontSize: 11,
                            ),
                          ),
                          Text(
                            activa ? 'Activa' : 'Inactiva',
                            style: const TextStyle(
                              color: Colors.white,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
