import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../models/api_exception.dart';
import '../models/sesion.dart';
import '../services/auth_service.dart';
import '../services/sesion_controller.dart';
import '../widgets/vidrio.dart';

/// Continúa el inicio de sesión: si el servidor ya abrió la sesión (sin código) entra directo a la app;
/// si pide código, muestra la pantalla de verificación.
void continuarInicioSesion(BuildContext context, DesafioOtp desafio, {bool reemplazar = false}) {
  final sesion = desafio.sesion;
  if (!desafio.requiere2fa && sesion != null) {
    SesionController.instancia.iniciar(sesion);
    Navigator.of(context).popUntil((r) => r.isFirst);
    if (sesion.sesionesCerradas > 0) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Se cerró la sesión que tenías abierta en otro dispositivo.')),
      );
    }
    return;
  }
  final ruta = MaterialPageRoute(builder: (_) => OtpScreen(desafio: desafio));
  if (reemplazar) {
    Navigator.of(context).pushReplacement(ruta);
  } else {
    Navigator.of(context).push(ruta);
  }
}

/// Segundo factor: el código de 6 dígitos se valida en el servidor.
class OtpScreen extends StatefulWidget {
  final DesafioOtp desafio;
  const OtpScreen({super.key, required this.desafio});

  @override
  State<OtpScreen> createState() => _OtpScreenState();
}

class _OtpScreenState extends State<OtpScreen> {
  final _codigo = TextEditingController();
  final _auth = AuthService();
  late int _restante = widget.desafio.expiraEnSegundos;
  Timer? _timer;
  bool _verificando = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _timer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (_restante > 0) setState(() => _restante--);
    });
  }

  @override
  void dispose() {
    _timer?.cancel();
    _codigo.dispose();
    super.dispose();
  }

  Future<void> _verificar() async {
    if (_codigo.text.length != 6) return;
    setState(() {
      _verificando = true;
      _error = null;
    });
    try {
      final login = await _auth.verificar2fa(
        widget.desafio.idDesafio,
        _codigo.text,
      );
      SesionController.instancia.iniciar(login);
      if (!mounted) return;
      Navigator.of(context).popUntil((r) => r.isFirst);
      if (login.sesionesCerradas > 0) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text(
              'Se cerró la sesión que tenías abierta en otro dispositivo.',
            ),
          ),
        );
      }
    } on ApiException catch (e) {
      setState(() {
        _error = e.mensaje;
        _codigo.clear();
      });
    } finally {
      if (mounted) setState(() => _verificando = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    final expirado = _restante == 0;
    final mm = (_restante ~/ 60).toString().padLeft(2, '0');
    final ss = (_restante % 60).toString().padLeft(2, '0');

    return Scaffold(
      appBar: AppBar(title: const Text('Verificación en dos pasos')),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(20),
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 440),
              child: Vidrio(
                padding: const EdgeInsets.all(24),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Icon(
                      Icons.lock_person_outlined,
                      size: 56,
                      color: esquema.primary,
                    ),
                    const SizedBox(height: 16),
                    Text(
                      'Escribe el código de 6 dígitos que enviamos a ${widget.desafio.destino}.',
                      textAlign: TextAlign.center,
                      style: Theme.of(context).textTheme.bodyLarge,
                    ),
                    const SizedBox(height: 16),
                    if (widget.desafio.cerraraSesionPrevia)
                      Card(
                        color: Colors.amber.shade100,
                        child: const ListTile(
                          leading: Icon(Icons.warning_amber_rounded),
                          title: Text(
                            'Al verificar, se cerrará tu sesión en el otro dispositivo.',
                          ),
                        ),
                      ),
                    if (widget.desafio.otpDemo != null)
                      Card(
                        color: esquema.secondaryContainer,
                        child: ListTile(
                          leading: const Icon(Icons.science_outlined),
                          title: const Text('Modo demostración'),
                          subtitle: Text(
                            'Código: ${widget.desafio.otpDemo}',
                            style: const TextStyle(
                              fontWeight: FontWeight.w700,
                              letterSpacing: 2,
                            ),
                          ),
                        ),
                      ),
                    const SizedBox(height: 16),
                    TextField(
                      controller: _codigo,
                      autofocus: true,
                      enabled: !expirado,
                      keyboardType: TextInputType.number,
                      textAlign: TextAlign.center,
                      maxLength: 6,
                      autofillHints: const [AutofillHints.oneTimeCode],
                      inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                      style: const TextStyle(
                        fontSize: 30,
                        letterSpacing: 14,
                        fontWeight: FontWeight.w600,
                      ),
                      decoration: InputDecoration(
                        labelText: 'Código',
                        errorText: _error,
                        counterText: '',
                      ),
                      onChanged: (v) {
                        setState(() {});
                        if (v.length == 6) _verificar();
                      },
                    ),
                    const SizedBox(height: 8),
                    Text(
                      expirado
                          ? 'El código expiró. Vuelve a iniciar sesión.'
                          : 'Vence en $mm:$ss',
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        color: expirado
                            ? esquema.error
                            : esquema.onSurfaceVariant,
                      ),
                    ),
                    const SizedBox(height: 24),
                    FilledButton(
                      onPressed:
                          (_verificando || expirado || _codigo.text.length != 6)
                          ? null
                          : _verificar,
                      style: FilledButton.styleFrom(
                        minimumSize: const Size.fromHeight(52),
                      ),
                      child: Text(
                        _verificando ? 'Verificando…' : 'Verificar e ingresar',
                      ),
                    ),
                    TextButton(
                      onPressed: () => Navigator.of(context).pop(),
                      child: const Text('Volver al inicio de sesión'),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
