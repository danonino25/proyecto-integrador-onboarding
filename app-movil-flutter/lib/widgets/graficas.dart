import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../utils/formato.dart';
import 'vidrio.dart';

class PuntoGrafica {
  final String etiqueta;
  final double valor;
  const PuntoGrafica(this.etiqueta, this.valor);
}

/// Curva suave de gasto con columna resaltada en el máximo (como la 1a pantalla del frame).
class GraficaLinea extends StatelessWidget {
  final List<PuntoGrafica> puntos;
  const GraficaLinea({super.key, required this.puntos});

  @override
  Widget build(BuildContext context) {
    if (puntos.isEmpty) {
      return const SizedBox(
        height: 120,
        child: Center(
          child: Text(
            'Tus compras aparecerán aquí en una gráfica.',
            style: TextStyle(color: Paleta.sutil),
          ),
        ),
      );
    }
    return SizedBox(
      height: 190,
      width: double.infinity,
      child: CustomPaint(painter: _PintorLinea(puntos)),
    );
  }
}

class _PintorLinea extends CustomPainter {
  final List<PuntoGrafica> puntos;
  _PintorLinea(this.puntos);

  void _texto(
    Canvas c,
    String t,
    Offset o, {
    TextAlign alinear = TextAlign.center,
    bool negrita = false,
    double tam = 10,
  }) {
    final tp = TextPainter(
      text: TextSpan(
        text: t,
        style: TextStyle(
          color: negrita ? Paleta.texto : Paleta.sutil,
          fontSize: tam,
          fontWeight: negrita ? FontWeight.w700 : FontWeight.w400,
        ),
      ),
      textDirection: TextDirection.ltr,
    )..layout();
    final dx = alinear == TextAlign.center
        ? o.dx - tp.width / 2
        : (alinear == TextAlign.right ? o.dx - tp.width : o.dx);
    tp.paint(c, Offset(dx, o.dy - tp.height / 2));
  }

  @override
  void paint(Canvas canvas, Size size) {
    const izq = 38.0, der = 10.0, arr = 22.0, aba = 22.0;
    final ancho = size.width - izq - der, alto = size.height - arr - aba;
    final maximo = puntos.map((p) => p.valor).reduce(math.max);
    final tope = math.max((maximo / 100).ceil() * 100.0, 100.0);
    double x(int i) =>
        izq +
        (puntos.length == 1 ? ancho / 2 : i * ancho / (puntos.length - 1));
    double y(double v) => arr + alto - v / tope * alto;

    for (final f in [0.0, .25, .5, .75, 1.0]) {
      final v = tope * f;
      _texto(
        canvas,
        '\$${v >= 1000 ? '${(v / 1000).toStringAsFixed(1)}k' : v.toStringAsFixed(0)}',
        Offset(izq - 6, y(v)),
        alinear: TextAlign.right,
        tam: 9,
      );
    }

    final iMax = puntos.indexWhere((p) => p.valor == maximo);
    final columna = RRect.fromRectAndRadius(
      Rect.fromLTWH(x(iMax) - 18, arr, 36, alto),
      const Radius.circular(10),
    );
    canvas.drawRRect(
      columna,
      Paint()
        ..shader = LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [
            Paleta.primario.withValues(alpha: .45),
            Paleta.primario.withValues(alpha: .05),
          ],
        ).createShader(columna.outerRect),
    );

    final pts = [
      for (var i = 0; i < puntos.length; i++) Offset(x(i), y(puntos[i].valor)),
    ];
    final ruta = Path()..moveTo(pts.first.dx, pts.first.dy);
    for (var i = 1; i < pts.length; i++) {
      final p0 = i >= 2 ? pts[i - 2] : pts[i - 1],
          p1 = pts[i - 1],
          p2 = pts[i],
          p3 = i + 1 < pts.length ? pts[i + 1] : pts[i];
      ruta.cubicTo(
        p1.dx + (p2.dx - p0.dx) / 6,
        p1.dy + (p2.dy - p0.dy) / 6,
        p2.dx - (p3.dx - p1.dx) / 6,
        p2.dy - (p3.dy - p1.dy) / 6,
        p2.dx,
        p2.dy,
      );
    }
    canvas.drawPath(
      ruta,
      Paint()
        ..color = Paleta.primario
        ..style = PaintingStyle.stroke
        ..strokeWidth = 3.5
        ..strokeCap = StrokeCap.round,
    );

    final pm = pts[iMax];
    canvas.drawCircle(pm, 7, Paint()..color = Colors.white);
    canvas.drawCircle(
      pm,
      7,
      Paint()
        ..color = Paleta.primario
        ..style = PaintingStyle.stroke
        ..strokeWidth = 3,
    );
    final etiqueta = RRect.fromRectAndRadius(
      Rect.fromCenter(center: pm.translate(0, -20), width: 54, height: 20),
      const Radius.circular(7),
    );
    canvas.drawRRect(etiqueta, Paint()..color = Colors.white);
    _texto(
      canvas,
      dinero(maximo).replaceAll('.00', ''),
      pm.translate(0, -20),
      negrita: true,
    );

    for (var i = 0; i < puntos.length; i++) {
      _texto(canvas, puntos[i].etiqueta, Offset(x(i), size.height - 8), tam: 9);
    }
  }

  @override
  bool shouldRepaint(covariant _PintorLinea old) => old.puntos != puntos;
}

/// Anillo de gasto por categoría con el total al centro (como la 3a pantalla del frame).
class GraficaDona extends StatelessWidget {
  final Map<String, double> valores;
  final List<Color> colores;
  const GraficaDona({super.key, required this.valores, required this.colores});

  @override
  Widget build(BuildContext context) {
    final total = valores.values.fold(0.0, (a, b) => a + b);
    return Container(
      width: 200,
      height: 200,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        color: Colors.white.withValues(alpha: .7),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFF1E6865).withValues(alpha: .15),
            blurRadius: 24,
            offset: const Offset(0, 8),
          ),
        ],
      ),
      child: CustomPaint(
        painter: _PintorDona(valores.values.toList(), colores),
        child: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                dinero(total),
                style: const TextStyle(
                  fontSize: 22,
                  fontWeight: FontWeight.w800,
                  color: Paleta.texto,
                ),
              ),
              const Text(
                'Total gastado',
                style: TextStyle(color: Paleta.sutil, fontSize: 12),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _PintorDona extends CustomPainter {
  final List<double> valores;
  final List<Color> colores;
  _PintorDona(this.valores, this.colores);

  @override
  void paint(Canvas canvas, Size size) {
    final rect = Rect.fromCircle(
      center: size.center(Offset.zero),
      radius: size.width / 2 - 22,
    );
    final base = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = 18
      ..color = const Color(0xFFE2F6F3);
    canvas.drawArc(rect, 0, math.pi * 2, false, base);
    final total = valores.fold(0.0, (a, b) => a + b);
    if (total <= 0) return;
    var inicio = -math.pi / 2;
    for (var i = 0; i < valores.length; i++) {
      final barrido = valores[i] / total * math.pi * 2;
      canvas.drawArc(
        rect,
        inicio + .04,
        math.max(barrido - .08, .01),
        false,
        Paint()
          ..style = PaintingStyle.stroke
          ..strokeWidth = 18
          ..strokeCap = StrokeCap.round
          ..color = colores[i % colores.length],
      );
      inicio += barrido;
    }
  }

  @override
  bool shouldRepaint(covariant _PintorDona old) => old.valores != valores;
}

/// Barra con perilla (aspecto de slider del frame), solo informativa.
class BarraCategoria extends StatelessWidget {
  final String nombre;
  final double valor;
  final double maximo;
  final Color color;
  const BarraCategoria({
    super.key,
    required this.nombre,
    required this.valor,
    required this.maximo,
    required this.color,
  });

  @override
  Widget build(BuildContext context) {
    final f = maximo <= 0 ? 0.0 : (valor / maximo).clamp(0.0, 1.0);
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(Icons.circle, size: 10, color: color),
              const SizedBox(width: 6),
              Expanded(
                child: Text(
                  nombre,
                  style: const TextStyle(color: Paleta.texto),
                ),
              ),
              Text(
                dinero(valor),
                style: const TextStyle(
                  fontWeight: FontWeight.w800,
                  color: Paleta.texto,
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          LayoutBuilder(
            builder: (context, c) {
              final x = c.maxWidth * f;
              return SizedBox(
                height: 20,
                child: Stack(
                  alignment: Alignment.centerLeft,
                  clipBehavior: Clip.none,
                  children: [
                    Container(
                      height: 6,
                      decoration: BoxDecoration(
                        color: Colors.white.withValues(alpha: .8),
                        borderRadius: BorderRadius.circular(6),
                      ),
                    ),
                    Container(
                      height: 6,
                      width: x,
                      decoration: BoxDecoration(
                        gradient: const LinearGradient(
                          colors: [Color(0xFF6CD0C9), Paleta.primario],
                        ),
                        borderRadius: BorderRadius.circular(6),
                      ),
                    ),
                    Positioned(
                      left: (x - 9).clamp(0.0, c.maxWidth - 18),
                      child: Container(
                        width: 18,
                        height: 18,
                        decoration: BoxDecoration(
                          color: Colors.white,
                          shape: BoxShape.circle,
                          border: Border.all(
                            color: const Color(0xFF8FDCD6),
                            width: 4,
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              );
            },
          ),
        ],
      ),
    );
  }
}
