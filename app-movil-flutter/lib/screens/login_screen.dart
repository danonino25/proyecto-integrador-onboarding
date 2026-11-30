import 'package:flutter/material.dart';

import '../models/api_exception.dart';
import '../models/sesion.dart';
import '../services/auth_service.dart';
import '../widgets/sesion_activa_dialog.dart';
import 'otp_screen.dart';

class LoginScreen extends StatefulWidget {
  final String? aviso;
  const LoginScreen({super.key, this.aviso});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _form = GlobalKey<FormState>();
  final _usuario = TextEditingController();
  final _password = TextEditingController();
  final _auth = AuthService();
  bool _cargando = false;
  bool _verPassword = false;
  String? _error;

  @override
  void dispose() {
    _usuario.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _entrar() async {
    if (!_form.currentState!.validate()) return;
    setState(() {
      _cargando = true;
      _error = null;
    });
    try {
      final desafio = await _auth.login(_usuario.text.trim(), _password.text);
      _irAOtp(desafio);
    } on ApiException catch (e) {
      if (e.sesionActivaEnOtroDispositivo && mounted) {
        await _manejarSesionActiva(SesionActiva.fromJson(Map<String, dynamic>.from(e.datos ?? {}), e.mensaje));
      } else {
        setState(() => _error = e.mensaje);
      }
    } finally {
      if (mounted) setState(() => _cargando = false);
    }
  }

  Future<void> _manejarSesionActiva(SesionActiva activa) async {
    final desafio = await showDialog<DesafioOtp>(
      context: context,
      barrierDismissible: false,
      builder: (_) => SesionActivaDialog(
        sesion: activa,
        onConfirmar: () => _auth.forzarCierreSesion(_usuario.text.trim(), _password.text),
      ),
    );
    if (desafio != null) _irAOtp(desafio);
  }

  void _irAOtp(DesafioOtp desafio) {
    if (!mounted) return;
    Navigator.of(context).push(MaterialPageRoute(builder: (_) => OtpScreen(desafio: desafio)));
  }

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Form(
                key: _form,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Align(
                      alignment: Alignment.centerLeft,
                      child: Container(
                        width: 64,
                        height: 64,
                        alignment: Alignment.center,
                        decoration: BoxDecoration(color: esquema.primary, borderRadius: BorderRadius.circular(18)),
                        child: Text('P', style: TextStyle(color: esquema.onPrimary, fontSize: 30, fontWeight: FontWeight.w800)),
                      ),
                    ),
                    const SizedBox(height: 20),
                    Text('PagoFácil', style: Theme.of(context).textTheme.headlineMedium?.copyWith(fontWeight: FontWeight.w700)),
                    const SizedBox(height: 4),
                    Text('Recargas, paquetes y pago de servicios. Usa las mismas credenciales que en la Web.',
                        style: TextStyle(color: esquema.onSurfaceVariant)),
                    const SizedBox(height: 28),
                    if (widget.aviso != null) ...[
                      _Aviso(texto: widget.aviso!, color: Colors.amber.shade100, icono: Icons.info_outline),
                      const SizedBox(height: 16),
                    ],
                    TextFormField(
                      controller: _usuario,
                      keyboardType: TextInputType.emailAddress,
                      autofillHints: const [AutofillHints.username],
                      decoration: const InputDecoration(labelText: 'Correo electrónico', prefixIcon: Icon(Icons.mail_outline)),
                      validator: (v) => (v == null || !v.contains('@')) ? 'Escribe un correo válido' : null,
                    ),
                    const SizedBox(height: 16),
                    TextFormField(
                      controller: _password,
                      obscureText: !_verPassword,
                      autofillHints: const [AutofillHints.password],
                      decoration: InputDecoration(
                        labelText: 'Contraseña',
                        prefixIcon: const Icon(Icons.lock_outline),
                        suffixIcon: IconButton(
                          tooltip: _verPassword ? 'Ocultar contraseña' : 'Mostrar contraseña',
                          icon: Icon(_verPassword ? Icons.visibility_off : Icons.visibility),
                          onPressed: () => setState(() => _verPassword = !_verPassword),
                        ),
                      ),
                      validator: (v) => (v == null || v.isEmpty) ? 'Escribe tu contraseña' : null,
                      onFieldSubmitted: (_) => _entrar(),
                    ),
                    if (_error != null) ...[
                      const SizedBox(height: 16),
                      _Aviso(texto: _error!, color: esquema.errorContainer, icono: Icons.error_outline),
                    ],
                    const SizedBox(height: 24),
                    FilledButton(
                      onPressed: _cargando ? null : _entrar,
                      style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(52)),
                      child: _cargando
                          ? const SizedBox(width: 22, height: 22, child: CircularProgressIndicator(strokeWidth: 2.5))
                          : const Text('Continuar'),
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

class _Aviso extends StatelessWidget {
  final String texto;
  final Color color;
  final IconData icono;
  const _Aviso({required this.texto, required this.color, required this.icono});

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.all(12),
        decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(12)),
        child: Row(children: [Icon(icono, size: 20), const SizedBox(width: 10), Expanded(child: Text(texto))]),
      );
}
