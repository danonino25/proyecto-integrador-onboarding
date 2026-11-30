import 'dart:async';

import 'package:flutter/material.dart';

import '../models/api_exception.dart';
import '../models/producto.dart';
import '../services/comercio_service.dart';
import '../widgets/estado_vacio.dart';
import '../widgets/producto_card.dart';
import 'compra_screen.dart';

class CatalogoScreen extends StatefulWidget {
  final VoidCallback onCompra;
  const CatalogoScreen({super.key, required this.onCompra});

  @override
  State<CatalogoScreen> createState() => _CatalogoScreenState();
}

class _CatalogoScreenState extends State<CatalogoScreen> {
  final _servicio = ComercioService();
  final _busqueda = TextEditingController();
  Timer? _debounce;
  Catalogo? _catalogo;
  List<String> _todas = [];
  String _categoria = '';
  bool _cargando = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _cargar();
  }

  @override
  void dispose() {
    _debounce?.cancel();
    _busqueda.dispose();
    super.dispose();
  }

  /// Los filtros viajan en el cuerpo de POST /api/productos/catalogo.
  Future<void> _cargar() async {
    setState(() {
      _cargando = true;
      _error = null;
    });
    try {
      final c = await _servicio.catalogo(
        categoria: _categoria,
        busqueda: _busqueda.text.trim(),
      );
      if (!mounted) return;
      setState(() {
        _catalogo = c;
        if (_categoria.isEmpty && _busqueda.text.isEmpty)
          _todas = c.categorias.map((x) => x.nombre).toList();
      });
    } on ApiException catch (e) {
      if (mounted && !e.sesionInvalida) setState(() => _error = e.mensaje);
    } finally {
      if (mounted) setState(() => _cargando = false);
    }
  }

  void _buscar(String _) {
    _debounce?.cancel();
    _debounce = Timer(const Duration(milliseconds: 350), _cargar);
  }

  Future<void> _comprar(Producto p) async {
    final comprado = await Navigator.of(
      context,
    ).push<bool>(MaterialPageRoute(builder: (_) => CompraScreen(producto: p)));
    if (comprado == true) widget.onCompra();
  }

  @override
  Widget build(BuildContext context) {
    final categorias = _catalogo?.categorias ?? [];
    return RefreshIndicator(
      onRefresh: _cargar,
      child: CustomScrollView(
        slivers: [
          SliverToBoxAdapter(
            child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
              child: SearchBar(
                controller: _busqueda,
                hintText: 'Buscar producto…',
                leading: const Icon(Icons.search),
                elevation: const WidgetStatePropertyAll(0),
                onChanged: _buscar,
              ),
            ),
          ),
          SliverToBoxAdapter(
            child: SizedBox(
              height: 52,
              child: ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(
                  horizontal: 12,
                  vertical: 8,
                ),
                children: [
                  _chip('Todas', ''),
                  for (final c in _todas) _chip(c, c),
                ],
              ),
            ),
          ),
          if (_catalogo != null)
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: _catalogo!.aviso != null
                    ? Card(
                        color: Colors.amber.shade100,
                        child: ListTile(
                          leading: const Icon(Icons.warning_amber_rounded),
                          title: Text(_catalogo!.aviso!),
                        ),
                      )
                    : Text(
                        'Catálogo PagoFácil · ${_catalogo!.totalProductos} productos',
                        style: Theme.of(context).textTheme.labelSmall,
                      ),
              ),
            ),
          if (_cargando && _catalogo == null)
            const SliverFillRemaining(
              child: Center(child: CircularProgressIndicator()),
            )
          else if (_error != null)
            SliverFillRemaining(
              hasScrollBody: false,
              child: EstadoVacio(
                icono: Icons.cloud_off,
                titulo: 'No se pudo cargar el catálogo',
                detalle: _error!,
                accion: 'Reintentar',
                onAccion: _cargar,
              ),
            )
          else if (categorias.isEmpty)
            SliverFillRemaining(
              hasScrollBody: false,
              child: EstadoVacio(
                icono: Icons.search_off,
                titulo: 'Sin resultados',
                detalle: 'No encontramos productos con esos filtros.',
                accion: 'Limpiar filtros',
                onAccion: () {
                  _busqueda.clear();
                  _categoria = '';
                  _cargar();
                },
              ),
            )
          else
            for (final cat in categorias) ...[
              SliverToBoxAdapter(
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(16, 16, 16, 8),
                  child: Text(
                    '${cat.nombre} (${cat.productos.length})',
                    style: Theme.of(context).textTheme.titleMedium
                        ?.copyWith(fontWeight: FontWeight.w700),
                  ),
                ),
              ),
              SliverPadding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                sliver: SliverGrid.builder(
                  gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
                    maxCrossAxisExtent: 240,
                    mainAxisExtent: 250,
                    crossAxisSpacing: 12,
                    mainAxisSpacing: 12,
                  ),
                  itemCount: cat.productos.length,
                  itemBuilder: (_, i) => ProductoCard(
                    producto: cat.productos[i],
                    imagenCategoria: cat.urlImagen,
                    onComprar: () => _comprar(cat.productos[i]),
                  ),
                ),
              ),
            ],
          const SliverToBoxAdapter(child: SizedBox(height: 120)),
        ],
      ),
    );
  }

  Widget _chip(String texto, String valor) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: 4),
    child: ChoiceChip(
      label: Text(texto),
      selected: _categoria == valor,
      onSelected: (_) {
        setState(() => _categoria = valor);
        _cargar();
      },
    ),
  );
}
