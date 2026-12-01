import 'package:flutter/material.dart';

import '../models/api_exception.dart';
import '../models/sesion.dart';
import '../services/auth_service.dart';
import '../widgets/sesion_activa_dialog.dart';
import '../widgets/vidrio.dart';
import 'otp_screen.dart';
import 'registro_screen.dart';

/// Acceso: "Iniciar sesión" o "Crear cuenta". En ambos casos el siguiente paso es el 2FA (OTP).
class LoginScreen extends StatefulWidget {
  final String? aviso;
  const LoginScreen({super.key, this.aviso});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _auth = AuthService();
  bool _registro = false;
  bool _cargando = false;
  String? _error;

  // Login
  final _formLogin = GlobalKey<FormState>();
  final _usuario = TextEditingController();
  final _password = TextEditingController();
  bool _verPassword = false;

  @override
  void dispose() {
    for (final c in [_usuario, _password]) {
      c.dispose();
    }
    super.dispose();
  }

  Future<void> _entrar(String correo, String clave) async {
    try {
      final desafio = await _auth.login(correo.trim(), clave);
      _irAOtp(desafio);
    } on ApiException catch (e) {
      if (e.sesionActivaEnOtroDispositivo && mounted) {
        await _manejarSesionActiva(
          SesionActiva.fromJson(
            Map<String, dynamic>.from(e.datos ?? {}),
            e.mensaje,
          ),
          correo,
          clave,
        );
      } else {
        setState(() => _error = e.mensaje);
      }
    }
  }

  Future<void> _enviarLogin() async {
    if (!_formLogin.currentState!.validate()) return;
    setState(() {
      _cargando = true;
      _error = null;
    });
    await _entrar(_usuario.text, _password.text);
    if (mounted) setState(() => _cargando = false);
  }

  /// El registro completo (datos personales, CURP/RFC, domicilio, empleo y acceso) vive en su propia pantalla.
  void _abrirRegistro() {
    Navigator.of(context).push(MaterialPageRoute(builder: (_) => const RegistroScreen()));
  }

  Future<void> _manejarSesionActiva(
    SesionActiva activa,
    String correo,
    String clave,
  ) async {
    final desafio = await showDialog<DesafioOtp>(
      context: context,
      barrierDismissible: false,
      builder: (_) => SesionActivaDialog(
        sesion: activa,
        onConfirmar: () => _auth.forzarCierreSesion(correo.trim(), clave),
      ),
    );
    if (desafio != null) _irAOtp(desafio);
  }

  void _irAOtp(DesafioOtp desafio) {
    if (!mounted) return;
    Navigator.of(context)
        .push(MaterialPageRoute(builder: (_) => OtpScreen(desafio: desafio)));
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 440),
              child: Vidrio(
                padding: const EdgeInsets.all(24),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Row(
                      children: [
                        Container(
                          width: 50,
                          height: 50,
                          alignment: Alignment.center,
                          decoration: BoxDecoration(
                            gradient: Paleta.degradadoBoton,
                            borderRadius: BorderRadius.circular(16),
                          ),
                          child: const Text(
                            'P',
                            style: TextStyle(
                              color: Colors.white,
                              fontSize: 24,
                              fontWeight: FontWeight.w800,
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),
                        const Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'PagoFácil',
                                style: TextStyle(
                                  fontSize: 22,
                                  fontWeight: FontWeight.w800,
                                  color: Paleta.texto,
                                ),
                              ),
                              Text(
                                'Recargas, paquetes y pago de servicios',
                                style: TextStyle(
                                  color: Paleta.sutil,
                                  fontSize: 12,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 20),
                    _Segmentado(
                      registro: _registro,
                      onCambio: (r) => setState(() {
                        _registro = r;
                        _error = null;
                      }),
                    ),
                    const SizedBox(height: 18),
                    if (widget.aviso != null) ...[
                      _Aviso(
                        texto: widget.aviso!,
                        color: Colors.amber.shade100,
                        icono: Icons.info_outline,
                      ),
                      const SizedBox(height: 14),
                    ],
                    _registro ? _formularioRegistro() : _formularioLogin(),
                    if (_error != null) ...[
                      const SizedBox(height: 12),
                      _Aviso(
                        texto: _error!,
                        color: Theme.of(context).colorScheme.errorContainer,
                        icono: Icons.error_outline,
                      ),
                    ],
                    const SizedBox(height: 18),
                    _BotonDegradado(
                      texto: _cargando
                          ? 'Validando…'
                          : (_registro ? 'Comenzar registro' : 'Continuar'),
                      cargando: _cargando,
                      onPressed: _cargando
                          ? null
                          : (_registro ? _abrirRegistro : _enviarLogin),
                    ),
                    const SizedBox(height: 14),
                    const Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Icon(
                          Icons.shield_outlined,
                          size: 16,
                          color: Paleta.sutil,
                        ),
                        SizedBox(width: 6),
                        Text(
                          'Verificación en dos pasos · una sesión a la vez',
                          style: TextStyle(color: Paleta.sutil, fontSize: 12),
                        ),
                      ],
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

  Widget _formularioLogin() => Form(
    key: _formLogin,
    child: Column(
      children: [
        TextFormField(
          controller: _usuario,
          keyboardType: TextInputType.emailAddress,
          autofillHints: const [AutofillHints.email],
          decoration: const InputDecoration(
            labelText: 'Correo electrónico',
            prefixIcon: Icon(Icons.mail_outline),
          ),
          validator: (v) => (v == null || !v.contains('@'))
              ? 'Escribe un correo válido'
              : null,
        ),
        const SizedBox(height: 14),
        TextFormField(
          controller: _password,
          obscureText: !_verPassword,
          // Sin pista de autollenado: la contraseña no se sugiere ni se guarda automáticamente.
          enableSuggestions: false,
          autocorrect: false,
          decoration: InputDecoration(
            labelText: 'Contraseña',
            prefixIcon: const Icon(Icons.lock_outline),
            suffixIcon: IconButton(
              tooltip: _verPassword
                  ? 'Ocultar contraseña'
                  : 'Mostrar contraseña',
              icon: Icon(
                _verPassword ? Icons.visibility_off : Icons.visibility,
              ),
              onPressed: () => setState(() => _verPassword = !_verPassword),
            ),
          ),
          validator: (v) =>
              (v == null || v.isEmpty) ? 'Escribe tu contraseña' : null,
          onFieldSubmitted: (_) => _enviarLogin(),
        ),
      ],
    ),
  );

  Widget _formularioRegistro() => const Column(
    crossAxisAlignment: CrossAxisAlignment.stretch,
    children: [
      Text(
        'Abre tu cuenta en 7 pasos: datos personales, CURP y RFC (los calculamos por ti), contacto, domicilio '
        '(se completa con tu código postal), información laboral y acceso.',
        style: TextStyle(color: Paleta.sutil, fontSize: 13),
      ),
      SizedBox(height: 10),
      Text(
        'Al terminar tendrás una cuenta bancaria ACTIVA con número único y verificaremos tu identidad con un código.',
        style: TextStyle(color: Paleta.sutil, fontSize: 13),
      ),
    ],
  );
}

class _Segmentado extends StatelessWidget {
  final bool registro;
  final ValueChanged<bool> onCambio;
  const _Segmentado({required this.registro, required this.onCambio});

  Widget _opcion(String texto, bool activa, VoidCallback onTap) => Expanded(
    child: Semantics(
      selected: activa,
      button: true,
      child: GestureDetector(
        onTap: onTap,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 180),
          padding: const EdgeInsets.symmetric(vertical: 11),
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: activa ? Colors.white : Colors.transparent,
            borderRadius: BorderRadius.circular(999),
            boxShadow: activa
                ? [
                    BoxShadow(
                      color: const Color(0xFF1E6865).withValues(alpha: .12),
                      blurRadius: 10,
                    ),
                  ]
                : null,
          ),
          child: Text(
            texto,
            style: TextStyle(
              fontWeight: FontWeight.w700,
              color: activa ? Paleta.primarioOscuro : Paleta.sutil,
            ),
          ),
        ),
      ),
    ),
  );

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.all(4),
    decoration: BoxDecoration(
      color: Colors.white.withValues(alpha: .5),
      borderRadius: BorderRadius.circular(999),
    ),
    child: Row(
      children: [
        _opcion('Iniciar sesión', !registro, () => onCambio(false)),
        _opcion('Crear cuenta', registro, () => onCambio(true)),
      ],
    ),
  );
}

class _BotonDegradado extends StatelessWidget {
  final String texto;
  final bool cargando;
  final VoidCallback? onPressed;
  const _BotonDegradado({
    required this.texto,
    required this.cargando,
    required this.onPressed,
  });

  @override
  Widget build(BuildContext context) => Opacity(
    opacity: onPressed == null ? .6 : 1,
    child: Container(
      decoration: BoxDecoration(
        gradient: Paleta.degradadoBoton,
        borderRadius: BorderRadius.circular(999),
        boxShadow: [
          BoxShadow(
            color: Paleta.primarioOscuro.withValues(alpha: .35),
            blurRadius: 16,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          borderRadius: BorderRadius.circular(999),
          onTap: onPressed,
          child: SizedBox(
            height: 54,
            child: Center(
              child: cargando
                  ? const SizedBox(
                      width: 22,
                      height: 22,
                      child: CircularProgressIndicator(
                        strokeWidth: 2.5,
                        color: Colors.white,
                      ),
                    )
                  : Text(
                      texto,
                      style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w700,
                        fontSize: 15,
                      ),
                    ),
            ),
          ),
        ),
      ),
    ),
  );
}

class _Aviso extends StatelessWidget {
  final String texto;
  final Color color;
  final IconData icono;
  const _Aviso({required this.texto, required this.color, required this.icono});

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.all(12),
    decoration: BoxDecoration(
      color: color,
      borderRadius: BorderRadius.circular(16),
    ),
    child: Row(
      children: [
        Icon(icono, size: 20),
        const SizedBox(width: 10),
        Expanded(child: Text(texto)),
      ],
    ),
  );
}
