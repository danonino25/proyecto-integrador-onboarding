import 'dart:ui';

import 'package:flutter/material.dart';

/// Paleta del diseño "glass" menta (igual a la Web).
class Paleta {
  static const primario = Color(0xFF3AAEA7);
  static const primarioOscuro = Color(0xFF26908A);
  static const primarioClaro = Color(0xFFD5F2EE);
  static const acento = Color(0xFF4F9FB8);
  static const texto = Color(0xFF1D3A39);
  static const sutil = Color(0xFF5C7C7A);
  static const degradado = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [Color(0xFFC4F0E4), Color(0xFFA6E0D8), Color(0xFF86C9CF)],
  );
  static const degradadoBoton = LinearGradient(
    colors: [Color(0xFF45BDB5), Color(0xFF2F9E98)],
  );
}

/// Fondo menta con círculos difuminados (se aplica a todas las pantallas desde main.dart).
class FondoMenta extends StatelessWidget {
  final Widget child;
  const FondoMenta({super.key, required this.child});

  @override
  Widget build(BuildContext context) {
    return DecoratedBox(
      decoration: const BoxDecoration(gradient: Paleta.degradado),
      child: Stack(
        children: [
          const Positioned(
            left: -110,
            top: 220,
            child: _Circulo(tam: 280, opacidad: .5),
          ),
          const Positioned(
            right: -90,
            bottom: 90,
            child: _Circulo(tam: 220, opacidad: .45),
          ),
          const Positioned(
            right: 40,
            top: -60,
            child: _Circulo(tam: 140, opacidad: .25, claro: true),
          ),
          Positioned.fill(child: child),
        ],
      ),
    );
  }
}

class _Circulo extends StatelessWidget {
  final double tam;
  final double opacidad;
  final bool claro;
  const _Circulo({
    required this.tam,
    required this.opacidad,
    this.claro = false,
  });

  @override
  Widget build(BuildContext context) => Container(
    width: tam,
    height: tam,
    decoration: BoxDecoration(
      shape: BoxShape.circle,
      gradient: RadialGradient(
        center: const Alignment(-.3, -.3),
        colors: claro
            ? [
                Colors.white.withValues(alpha: .9),
                Colors.white.withValues(alpha: .3),
              ]
            : [
                const Color(0xFF6FB3C6).withValues(alpha: opacidad),
                const Color(0xFF3F8FA8).withValues(alpha: opacidad),
              ],
      ),
    ),
  );
}

/// Tarjeta de vidrio esmerilado: blanco translúcido + desenfoque + borde claro.
class Vidrio extends StatelessWidget {
  final Widget child;
  final EdgeInsetsGeometry padding;
  final double radio;
  final double opacidad;
  const Vidrio({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.all(18),
    this.radio = 26,
    this.opacidad = .55,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(radio),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFF1E6865).withValues(alpha: .12),
            blurRadius: 30,
            offset: const Offset(0, 10),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(radio),
        child: BackdropFilter(
          filter: ImageFilter.blur(sigmaX: 18, sigmaY: 18),
          child: Container(
            padding: padding,
            decoration: BoxDecoration(
              color: Colors.white.withValues(alpha: opacidad),
              borderRadius: BorderRadius.circular(radio),
              border: Border.all(color: Colors.white.withValues(alpha: .75)),
            ),
            child: child,
          ),
        ),
      ),
    );
  }
}

/// Avatar circular con iniciales (como la foto de perfil del frame).
class AvatarIniciales extends StatelessWidget {
  final String nombre;
  final double tam;
  const AvatarIniciales({super.key, required this.nombre, this.tam = 52});

  static String iniciales(String n) {
    final partes = n
        .split(' ')
        .where((p) => p.isNotEmpty)
        .take(2)
        .map((p) => p[0].toUpperCase())
        .join();
    return partes.isEmpty ? 'U' : partes;
  }

  @override
  Widget build(BuildContext context) => Container(
    width: tam,
    height: tam,
    alignment: Alignment.center,
    decoration: BoxDecoration(
      shape: BoxShape.circle,
      gradient: const LinearGradient(
        begin: Alignment.topCenter,
        end: Alignment.bottomCenter,
        colors: [Colors.white, Color(0xFFCFEEEA)],
      ),
      border: Border.all(color: Colors.white, width: 3),
      boxShadow: [
        BoxShadow(
          color: const Color(0xFF1E6865).withValues(alpha: .15),
          blurRadius: 12,
          offset: const Offset(0, 4),
        ),
      ],
    ),
    child: Text(
      iniciales(nombre),
      style: TextStyle(
        color: Paleta.primarioOscuro,
        fontWeight: FontWeight.w800,
        fontSize: tam * .34,
      ),
    ),
  );
}

/// Cuadro de ícono teal (como los íconos de las mini tarjetas del frame).
class IconoCuadro extends StatelessWidget {
  final IconData icono;
  final bool claro;
  const IconoCuadro(this.icono, {super.key, this.claro = false});

  @override
  Widget build(BuildContext context) => Container(
    width: 40,
    height: 40,
    decoration: BoxDecoration(
      color: claro ? Paleta.primarioClaro : Paleta.primario,
      borderRadius: BorderRadius.circular(12),
    ),
    child: Icon(
      icono,
      size: 20,
      color: claro ? Paleta.primarioOscuro : Colors.white,
    ),
  );
}

/// Botón redondo blanco (como el botón de menú del frame).
class BotonRedondo extends StatelessWidget {
  final IconData icono;
  final VoidCallback? onPressed;
  final String tooltip;
  const BotonRedondo({
    super.key,
    required this.icono,
    required this.onPressed,
    required this.tooltip,
  });

  @override
  Widget build(BuildContext context) => Tooltip(
    message: tooltip,
    child: Material(
      color: Colors.white.withValues(alpha: .8),
      shape: const CircleBorder(side: BorderSide(color: Colors.white)),
      elevation: 0,
      child: InkWell(
        customBorder: const CircleBorder(),
        onTap: onPressed,
        child: SizedBox(
          width: 44,
          height: 44,
          child: Icon(icono, color: Paleta.primarioOscuro),
        ),
      ),
    ),
  );
}
