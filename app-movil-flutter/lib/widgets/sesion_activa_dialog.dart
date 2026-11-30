import 'package:flutter/material.dart';

import '../models/api_exception.dart';
import '../models/sesion.dart';
import '../utils/formato.dart';

/// Alerta de sesión única: el usuario ya tiene una sesión abierta en otro dispositivo.
/// Devuelve el nuevo [DesafioOtp] si el usuario confirma el cierre, o null si cancela.
class SesionActivaDialog extends StatefulWidget {
  final SesionActiva sesion;
  final Future<DesafioOtp> Function() onConfirmar;

  const SesionActivaDialog({
    super.key,
    required this.sesion,
    required this.onConfirmar,
  });

  @override
  State<SesionActivaDialog> createState() => _SesionActivaDialogState();
}

class _SesionActivaDialogState extends State<SesionActivaDialog> {
  bool _enviando = false;
  String? _error;

  Future<void> _confirmar() async {
    setState(() {
      _enviando = true;
      _error = null;
    });
    try {
      final desafio = await widget.onConfirmar();
      if (mounted) Navigator.of(context).pop(desafio);
    } on ApiException catch (e) {
      setState(() {
        _error = e.mensaje;
        _enviando = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final otro = widget.sesion.plataformaActiva == 'WEB'
        ? 'la Web'
        : 'otro celular';
    return AlertDialog(
      icon: Icon(Icons.devices_other, color: Colors.amber.shade800, size: 36),
      title: const Text('Ya tienes una sesión abierta'),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Tu cuenta está abierta en ${nombrePlataforma(widget.sesion.plataformaActiva)} '
            'desde el ${fechaHora(widget.sesion.fechaInicio)}. Solo se permite una sesión a la vez.',
          ),
          const SizedBox(height: 12),
          Text(
            'Si continúas, esa sesión se cerrará cuando confirmes el código de verificación.',
            style: TextStyle(
              color: Theme.of(context).colorScheme.onSurfaceVariant,
            ),
          ),
          if (_error != null) ...[
            const SizedBox(height: 12),
            Text(
              _error!,
              style: TextStyle(color: Theme.of(context).colorScheme.error),
            ),
          ],
        ],
      ),
      actions: [
        TextButton(
          onPressed: _enviando ? null : () => Navigator.of(context).pop(),
          child: const Text('Cancelar'),
        ),
        FilledButton(
          style: FilledButton.styleFrom(
            backgroundColor: Theme.of(context).colorScheme.error,
          ),
          onPressed: _enviando ? null : _confirmar,
          child: Text(
            _enviando ? 'Enviando código…' : 'Cerrar sesión en $otro',
          ),
        ),
      ],
    );
  }
}
