import 'package:flutter/material.dart';
import 'package:flutter_svg/flutter_svg.dart';

import '../models/producto.dart';
import '../services/api_client.dart';
import '../utils/formato.dart';

class ProductoCard extends StatelessWidget {
  final Producto producto;
  final String? imagenCategoria;
  final VoidCallback onComprar;

  const ProductoCard({
    super.key,
    required this.producto,
    this.imagenCategoria,
    required this.onComprar,
  });

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    final precio = producto.montoFijo
        ? dinero(producto.precio)
        : (producto.comisionAplicable > 0
              ? 'Monto libre + ${dinero(producto.comisionAplicable)}'
              : 'Monto libre');

    return Card(
      clipBehavior: Clip.antiAlias,
      margin: EdgeInsets.zero,
      child: InkWell(
        onTap: onComprar,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              height: 90,
              color: esquema.surfaceContainerLowest,
              padding: const EdgeInsets.all(10),
              child: ImagenProducto(
                url: producto.urlImagen,
                respaldo: imagenCategoria,
              ),
            ),
            Expanded(
              child: Padding(
                padding: const EdgeInsets.all(10),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    if (producto.servicio.isNotEmpty)
                      Text(
                        producto.servicio.toUpperCase(),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: Theme.of(context).textTheme.labelSmall
                            ?.copyWith(color: esquema.onSurfaceVariant),
                      ),
                    Text(
                      producto.nombre,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontWeight: FontWeight.w700),
                    ),
                    const Spacer(),
                    Text(
                      precio,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontWeight: FontWeight.w700),
                    ),
                    const SizedBox(height: 6),
                    SizedBox(
                      width: double.infinity,
                      child: FilledButton.tonal(
                        onPressed: onComprar,
                        child: const Text('Comprar'),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Logo oficial del servicio (PNG de Gestopago) con respaldo al ícono SVG de la categoría.
class ImagenProducto extends StatelessWidget {
  final String? url;
  final String? respaldo;
  const ImagenProducto({super.key, this.url, this.respaldo});

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    Widget icono() {
      final r = ApiClient.urlImagen(respaldo);
      if (r != null && r.toLowerCase().endsWith('.svg')) {
        return SvgPicture.network(
          r,
          fit: BoxFit.contain,
          placeholderBuilder: (_) => const SizedBox(),
        );
      }
      return Icon(Icons.shopping_bag_outlined, color: esquema.primary);
    }

    final u = ApiClient.urlImagen(url);
    if (u == null) return icono();
    if (u.toLowerCase().endsWith('.svg')) {
      return SvgPicture.network(
        u,
        fit: BoxFit.contain,
        placeholderBuilder: (_) => const SizedBox(),
        errorBuilder: (_, _, _) => icono(),
      );
    }
    // En Flutter Web los logos de otro dominio se muestran como <img> si no hay CORS.
    return Image.network(
      u,
      fit: BoxFit.contain,
      webHtmlElementStrategy: WebHtmlElementStrategy.fallback,
      errorBuilder: (_, _, _) => icono(),
    );
  }
}
