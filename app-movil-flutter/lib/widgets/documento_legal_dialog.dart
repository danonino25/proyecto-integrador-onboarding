import 'package:flutter/material.dart';

import '../models/catalogos.dart';
import 'vidrio.dart';

/// Muestra el texto completo de los términos o del aviso de privacidad a pantalla completa.
/// Devuelve true si el usuario lo aceptó ("He leído y acepto" se habilita al llegar al final).
Future<bool?> mostrarDocumentoLegal(BuildContext context, DocumentoLegal doc, {bool conAceptar = true}) {
  return Navigator.of(context).push<bool>(MaterialPageRoute(
    fullscreenDialog: true,
    builder: (_) => _DocumentoLegalPantalla(doc: doc, conAceptar: conAceptar),
  ));
}

class _DocumentoLegalPantalla extends StatefulWidget {
  final DocumentoLegal doc;
  final bool conAceptar;
  const _DocumentoLegalPantalla({required this.doc, required this.conAceptar});

  @override
  State<_DocumentoLegalPantalla> createState() => _DocumentoLegalPantallaState();
}

class _DocumentoLegalPantallaState extends State<_DocumentoLegalPantalla> {
  final _scroll = ScrollController();
  bool _leido = false;

  @override
  void initState() {
    super.initState();
    _scroll.addListener(_revisar);
    // Si el texto cabe en pantalla sin desplazarse, se considera leído.
    WidgetsBinding.instance.addPostFrameCallback((_) => _revisar());
  }

  void _revisar() {
    if (_leido || !_scroll.hasClients) return;
    if (_scroll.position.pixels >= _scroll.position.maxScrollExtent - 24) setState(() => _leido = true);
  }

  @override
  void dispose() {
    _scroll.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final d = widget.doc;
    return Scaffold(
      appBar: AppBar(title: Text(d.titulo)),
      body: SafeArea(
        child: Column(children: [
          Expanded(
            child: Scrollbar(
              controller: _scroll,
              thumbVisibility: true,
              child: ListView(
                controller: _scroll,
                padding: const EdgeInsets.fromLTRB(20, 12, 20, 24),
                children: [
                  Text('Versión ${d.version} · vigente desde el ${d.vigencia}', style: const TextStyle(color: Paleta.sutil, fontSize: 12)),
                  const SizedBox(height: 10),
                  Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(color: const Color(0xFFD5F2EE), borderRadius: BorderRadius.circular(14)),
                    child: Text(d.resumen),
                  ),
                  for (final (titulo, parrafos) in d.secciones) ...[
                    const SizedBox(height: 16),
                    Text(titulo, style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 15, color: Paleta.primarioOscuro)),
                    for (final p in parrafos) Padding(padding: const EdgeInsets.only(top: 6), child: Text(p, style: const TextStyle(height: 1.45))),
                  ],
                ],
              ),
            ),
          ),
          if (widget.conAceptar)
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
              child: Column(mainAxisSize: MainAxisSize.min, children: [
                if (!_leido)
                  const Padding(
                    padding: EdgeInsets.only(bottom: 8),
                    child: Text('Desplázate hasta el final para poder aceptar', style: TextStyle(color: Paleta.sutil, fontSize: 12)),
                  ),
                FilledButton(
                  onPressed: _leido ? () => Navigator.pop(context, true) : null,
                  style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(50)),
                  child: const Text('He leído y acepto'),
                ),
              ]),
            ),
        ]),
      ),
    );
  }
}
