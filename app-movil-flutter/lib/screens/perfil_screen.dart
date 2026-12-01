import 'package:flutter/material.dart';

import '../models/api_exception.dart';
import '../services/cliente_service.dart';
import '../services/sesion_controller.dart';
import '../utils/formato.dart';
import '../utils/validaciones.dart';
import '../widgets/vidrio.dart';

/// Expediente del cliente (solo lectura: CURP, RFC y número de cuenta no se modifican)
/// y cambio de contraseña con la misma política del registro.
class PerfilScreen extends StatefulWidget {
  const PerfilScreen({super.key});

  @override
  State<PerfilScreen> createState() => _PerfilScreenState();
}

class _PerfilScreenState extends State<PerfilScreen> {
  final _servicio = ClienteService();
  Map<String, dynamic>? _cliente;
  String? _error;

  @override
  void initState() {
    super.initState();
    _cargar();
  }

  Future<void> _cargar() async {
    final perfil = SesionController.instancia.perfil;
    if (perfil?.idCliente == null) {
      setState(() => _error = 'Tu usuario no tiene un expediente de cliente asociado.');
      return;
    }
    setState(() => _error = null);
    try {
      final c = await _servicio.consultar(perfil!.idCliente!);
      if (mounted) setState(() => _cliente = c);
    } on ApiException catch (e) {
      if (mounted) setState(() => _error = e.mensaje);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Mi perfil')),
      body: SafeArea(
        child: _cliente == null
            ? Center(
                child: _error == null
                    ? const CircularProgressIndicator()
                    : Padding(
                        padding: const EdgeInsets.all(24),
                        child: Column(mainAxisSize: MainAxisSize.min, children: [
                          Text(_error!, textAlign: TextAlign.center),
                          const SizedBox(height: 12),
                          OutlinedButton(onPressed: _cargar, child: const Text('Reintentar')),
                        ]),
                      ),
              )
            : RefreshIndicator(
                onRefresh: _cargar,
                child: ListView(
                  padding: const EdgeInsets.all(16),
                  children: _secciones(_cliente!),
                ),
              ),
      ),
    );
  }

  List<Widget> _secciones(Map<String, dynamic> c) {
    final d = Map<String, dynamic>.from(c['domicilio'] ?? {});
    final cuentas = (c['cuentas'] as List? ?? []).map((e) => Map<String, dynamic>.from(e)).toList();
    String fecha(dynamic v) => v == null ? '—' : v.toString().replaceFirst('T', ' ').split('.').first;
    String txt(dynamic v) => (v == null || v.toString().isEmpty) ? '—' : v.toString();

    return [
      Vidrio(
        child: Row(children: [
          AvatarIniciales(nombre: c['nombreCompleto'] ?? ''),
          const SizedBox(width: 12),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(c['nombreCompleto'] ?? '', style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w800)),
              Text('${c['edad']} años · cliente desde ${fecha(c['fechaRegistro']).split(' ').first}',
                  style: const TextStyle(color: Paleta.sutil, fontSize: 12)),
            ]),
          ),
          Chip(
            label: Text(c['activo'] == true ? 'ACTIVO' : 'INACTIVO'),
            backgroundColor: c['activo'] == true ? Colors.green.shade100 : Colors.red.shade100,
          ),
        ]),
      ),
      _seccion('Identidad', Icons.fingerprint, [
        ('CURP', txt(c['curp'])),
        ('RFC', txt(c['rfc'])),
        ('Nacimiento', '${txt(c['fechaNacimiento'])} · ${txt(c['entidadNacimiento'])}'),
        ('Sexo', txt(c['sexoDescripcion'])),
        ('Estado civil', txt(c['estadoCivilDescripcion'])),
        ('Nacionalidad', txt(c['nacionalidad'])),
      ], nota: 'CURP y RFC no se pueden modificar.'),
      _seccion('Contacto', Icons.contact_phone_outlined, [
        ('Correo', txt(c['correo'])),
        ('Móvil', txt(c['telefonoMovil'])),
        ('Alterno', txt(c['telefonoAlterno'])),
      ]),
      _seccion('Domicilio', Icons.home_outlined, [
        ('Calle', '${txt(d['calle'])} ${txt(d['numeroExterior'])}${(d['numeroInterior'] ?? '').toString().isEmpty ? '' : ' int. ${d['numeroInterior']}'}'),
        ('Colonia', txt(d['colonia'])),
        ('Municipio', txt(d['municipio'])),
        ('Estado', '${txt(d['estado'])} · ${txt(d['pais'])}'),
        ('C.P.', txt(d['codigoPostal'])),
      ]),
      _seccion('Información laboral', Icons.work_outline, [
        ('Sector', txt(c['sectorLaboralDescripcion'])),
        ('Puesto', txt(c['ocupacion'])),
        ('Empresa', txt(c['empresa'])),
        ('Ingreso', '${dinero(c['ingresoMensual'] as num?)} · ${txt(c['rangoIngresoDescripcion'])}'),
      ]),
      _seccion('Cuentas', Icons.account_balance_outlined, [
        for (final cu in cuentas)
          (cu['numeroCuenta'].toString(), '${dinero(cu['saldo'] as num?)} ${cu['moneda']} · ${cu['estatus']}'),
      ], nota: 'El número de cuenta no se puede modificar.'),
      if (c['consentimiento'] is Map && c['consentimiento']['versionTerminos'] != null)
        _seccion('Consentimientos', Icons.verified_user_outlined, [
          ('Términos', 'v${c['consentimiento']['versionTerminos']} · ${fecha(c['consentimiento']['fechaAceptaTerminos'])}'),
          ('Privacidad', 'v${c['consentimiento']['versionPrivacidad']} · ${fecha(c['consentimiento']['fechaAceptaPrivacidad'])}'),
        ]),
      const SizedBox(height: 6),
      FilledButton.icon(
        style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(50)),
        icon: const Icon(Icons.lock_reset),
        label: const Text('Cambiar contraseña'),
        onPressed: () => showModalBottomSheet(
          context: context,
          isScrollControlled: true,
          showDragHandle: true,
          builder: (_) => const _CambiarPassword(),
        ),
      ),
      const SizedBox(height: 24),
    ];
  }

  Widget _seccion(String titulo, IconData icono, List<(String, String)> filas, {String? nota}) => Padding(
        padding: const EdgeInsets.only(top: 14),
        child: Vidrio(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Row(children: [
              Icon(icono, color: Paleta.primarioOscuro),
              const SizedBox(width: 8),
              Text(titulo, style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 15)),
            ]),
            const SizedBox(height: 8),
            for (final (k, v) in filas)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 4),
                child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  SizedBox(width: 100, child: Text(k, style: const TextStyle(color: Paleta.sutil))),
                  Expanded(child: Text(v, style: const TextStyle(fontWeight: FontWeight.w600))),
                ]),
              ),
            if (nota != null) Padding(padding: const EdgeInsets.only(top: 6), child: Text(nota, style: const TextStyle(color: Paleta.sutil, fontSize: 12))),
          ]),
        ),
      );
}

class _CambiarPassword extends StatefulWidget {
  const _CambiarPassword();

  @override
  State<_CambiarPassword> createState() => _CambiarPasswordState();
}

class _CambiarPasswordState extends State<_CambiarPassword> {
  final _form = GlobalKey<FormState>();
  final _actual = TextEditingController();
  final _nueva = TextEditingController();
  final _confirmar = TextEditingController();
  bool _ver = false, _enviando = false;
  Map<String, String> _srv = {};

  @override
  void initState() {
    super.initState();
    _nueva.addListener(() => setState(() {}));
  }

  @override
  void dispose() {
    _actual.dispose();
    _nueva.dispose();
    _confirmar.dispose();
    super.dispose();
  }

  Future<void> _guardar() async {
    setState(() => _srv = {});
    if (!_form.currentState!.validate()) return;
    setState(() => _enviando = true);
    try {
      final msg = await ClienteService().cambiarPassword(
          SesionController.instancia.perfil!.idUsuario, _actual.text, _nueva.text, _confirmar.text);
      if (!mounted) return;
      Navigator.pop(context);
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(msg)));
    } on ApiException catch (e) {
      if (!mounted) return;
      setState(() => _srv = e.erroresPorCampo);
      _form.currentState!.validate();
      if (e.erroresPorCampo.isEmpty) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.mensaje)));
    } finally {
      if (mounted) setState(() => _enviando = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final p = _nueva.text;
    return Padding(
      padding: EdgeInsets.fromLTRB(20, 0, 20, 20 + MediaQuery.of(context).viewInsets.bottom),
      child: SingleChildScrollView(
        child: Form(
          key: _form,
          child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            const Text('Cambiar contraseña', style: TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
            const SizedBox(height: 4),
            const Text('Se cerrarán tus otras sesiones abiertas.', style: TextStyle(color: Paleta.sutil, fontSize: 13)),
            const SizedBox(height: 14),
            TextFormField(
              controller: _actual,
              obscureText: !_ver,
              maxLength: 64,
              decoration: const InputDecoration(labelText: 'Contraseña actual'),
              validator: (v) => (v ?? '').isEmpty ? 'Escribe tu contraseña actual' : _srv['passwordActual'],
            ),
            const SizedBox(height: 8),
            TextFormField(
              controller: _nueva,
              obscureText: !_ver,
              maxLength: 64,
              decoration: InputDecoration(
                labelText: 'Nueva contraseña',
                helperText: Ayuda.password,
                suffixIcon: IconButton(
                  icon: Icon(_ver ? Icons.visibility_off : Icons.visibility),
                  tooltip: _ver ? 'Ocultar' : 'Mostrar',
                  onPressed: () => setState(() => _ver = !_ver),
                ),
              ),
              validator: (v) {
                if (!reglasPassword.every((r) => r.ok(v ?? ''))) return 'La contraseña no cumple todos los requisitos';
                if (v == _actual.text) return 'Debe ser distinta a la actual';
                return _srv['passwordNueva'];
              },
            ),
            for (final r in reglasPassword)
              Row(children: [
                Icon(r.ok(p) ? Icons.check_circle : Icons.radio_button_unchecked, size: 16, color: r.ok(p) ? Colors.green.shade700 : Paleta.sutil),
                const SizedBox(width: 6),
                Text(r.texto, style: TextStyle(fontSize: 12, color: r.ok(p) ? Colors.green.shade800 : Paleta.sutil)),
              ]),
            const SizedBox(height: 12),
            TextFormField(
              controller: _confirmar,
              obscureText: !_ver,
              maxLength: 64,
              decoration: const InputDecoration(labelText: 'Confirmar nueva contraseña'),
              validator: (v) => v != _nueva.text ? 'Las contraseñas no coinciden' : _srv['confirmarPassword'],
            ),
            const SizedBox(height: 12),
            FilledButton(
              onPressed: _enviando ? null : _guardar,
              style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(50)),
              child: Text(_enviando ? 'Guardando…' : 'Guardar contraseña'),
            ),
          ]),
        ),
      ),
    );
  }
}
