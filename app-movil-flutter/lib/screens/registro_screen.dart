import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../models/api_exception.dart';
import '../models/catalogos.dart';
import '../models/sesion.dart';
import '../services/auth_service.dart';
import '../services/cliente_service.dart';
import '../utils/formato.dart';
import '../utils/validaciones.dart';
import '../widgets/documento_legal_dialog.dart';
import '../widgets/sesion_activa_dialog.dart';
import '../widgets/vidrio.dart';
import 'otp_screen.dart';

/// Registro de cliente persona física en 7 pasos. Al terminar se crea la cuenta bancaria (ACTIVA)
/// y el usuario de acceso; luego se inicia sesión y se pide el segundo factor (OTP).
class RegistroScreen extends StatefulWidget {
  const RegistroScreen({super.key});

  @override
  State<RegistroScreen> createState() => _RegistroScreenState();
}

class _RegistroScreenState extends State<RegistroScreen> {
  static const _titulos = ['Datos personales', 'CURP y RFC', 'Contacto', 'Domicilio', 'Información laboral', 'Acceso y seguridad', 'Revisión'];

  final _servicio = ClienteService();
  final _auth = AuthService();
  final _formularios = List.generate(7, (_) => GlobalKey<FormState>());
  final c = <String, TextEditingController>{
    for (final k in ['nombre', 'segundoNombre', 'apellidoPaterno', 'apellidoMaterno', 'curp', 'rfc', 'correo', 'telefonoMovil',
      'telefonoAlterno', 'codigoPostal', 'municipio', 'colonia', 'calle', 'numeroExterior', 'numeroInterior', 'estadoTexto',
      'empresa', 'ingresoMensual', 'password', 'confirmarPassword', 'pin', 'codigoCorreo'])
      k: TextEditingController(),
  };

  Catalogos? _cat;
  String? _errorCatalogos;
  int _paso = 0;
  DateTime? _fechaNacimiento;
  String? _sexo, _estadoCivil, _entidad, _rango, _estado, _sector, _puesto;
  String _nacionalidad = 'MX', _pais = 'MX';
  bool _aceptaTerminos = false, _aceptaPrivacidad = false, _verPassword = false, _enviando = false, _calculando = false;

  // Verificación del correo: código enviado a la dirección; el registro exige el comprobante.
  Map<String, dynamic>? _envioCorreo;
  String? _idVerificacion, _correoVerificado, _mensajeCorreo, _errorCorreo;
  bool _procesandoCorreo = false;
  int _espera = 0;
  Timer? _temporizador;
  Map<String, DocumentoLegal>? _legales;
  List<String> _colonias = [];
  String? _mensajeCp, _notaCurp;
  String _ultimoCp = '';
  Map<String, String> _erroresServidor = {};

  @override
  void initState() {
    super.initState();
    _servicio.catalogos().then((v) => setState(() => _cat = v)).catchError((e) => setState(() => _errorCatalogos = '$e'));
    c['password']!.addListener(() => setState(() {}));
    c['curp']!.addListener(() => setState(() {}));
    c['codigoCorreo']!.addListener(() => setState(() {}));
    _servicio.legales().then((v) { if (mounted) setState(() => _legales = v); }).catchError((_) {});
  }

  @override
  void dispose() {
    _temporizador?.cancel();
    for (final x in c.values) {
      x.dispose();
    }
    super.dispose();
  }

  String? _srv(String campo) => _erroresServidor[campo];

  // ------------------------------------------------------------------ navegación

  void _siguiente() {
    setState(() => _erroresServidor = {});
    if (!(_formularios[_paso].currentState?.validate() ?? true)) return;
    if (_paso == 0 && _fechaNacimiento == null) return;
    if (_paso == 2 && !_correoEstaVerificado) {
      setState(() => _errorCorreo = 'Verifica tu correo con el código que te enviamos antes de continuar');
      return;
    }
    if (_paso == 5 && !_aceptaTerminos) {
      _aviso('Debes leer y aceptar los términos y condiciones');
      return;
    }
    if (_paso == 5 && !_aceptaPrivacidad) {
      _aviso('Debes leer y aceptar el aviso de privacidad');
      return;
    }
    setState(() => _paso++);
  }

  void _aviso(String m) => ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(m)));

  int _pasoDeCampo(String campo) {
    if (campo.startsWith('domicilio.')) return 3;
    const mapa = {
      'curp': 1, 'rfc': 1, 'correo': 2, 'telefonoMovil': 2, 'telefonoAlterno': 2, 'idVerificacionCorreo': 2,
      'sectorLaboral': 4, 'ocupacion': 4, 'empresa': 4, 'ingresoMensual': 4, 'rangoIngreso': 4,
      'password': 5, 'confirmarPassword': 5, 'pin': 5, 'aceptaTerminos': 5, 'aceptaPrivacidad': 5,
    };
    return mapa[campo] ?? 0;
  }

  // ------------------------------------------------------------------ servicios

  bool get _correoEstaVerificado => _idVerificacion != null && _correoVerificado == _t('correo').toLowerCase();

  void _alCambiarCorreo(String _) {
    if (_envioCorreo == null && _idVerificacion == null && _errorCorreo == null) return;
    // Un código enviado a otra dirección ya no sirve.
    _temporizador?.cancel();
    setState(() {
      _envioCorreo = null;
      _idVerificacion = null;
      _correoVerificado = null;
      _mensajeCorreo = null;
      _errorCorreo = null;
      _espera = 0;
      c['codigoCorreo']!.clear();
    });
  }

  Future<void> _enviarCodigoCorreo() async {
    final correo = _t('correo').toLowerCase();
    if (!Rx.correo.hasMatch(correo)) {
      setState(() => _errorCorreo = 'Escribe un correo válido (nombre@dominio.com)');
      return;
    }
    setState(() {
      _procesandoCorreo = true;
      _errorCorreo = null;
    });
    try {
      final r = await _servicio.verificarCorreo(correo, _t('nombre'));
      if (!mounted) return;
      c['codigoCorreo']!.clear();
      setState(() {
        _envioCorreo = r.datos;
        _mensajeCorreo = r.mensaje;
        _espera = (r.datos['reenviarEnSegundos'] as num?)?.toInt() ?? 60;
      });
      _temporizador?.cancel();
      _temporizador = Timer.periodic(const Duration(seconds: 1), (t) {
        if (!mounted || _espera <= 1) {
          t.cancel();
          if (mounted) setState(() => _espera = 0);
          return;
        }
        setState(() => _espera--);
      });
    } on ApiException catch (e) {
      if (mounted) setState(() => _errorCorreo = e.erroresPorCampo['correo'] ?? e.mensaje);
    } finally {
      if (mounted) setState(() => _procesandoCorreo = false);
    }
  }

  Future<void> _confirmarCodigoCorreo() async {
    if (_envioCorreo == null || c['codigoCorreo']!.text.length != 6) return;
    setState(() {
      _procesandoCorreo = true;
      _errorCorreo = null;
    });
    try {
      final id = await _servicio.confirmarCorreo(_envioCorreo!['idVerificacion'].toString(), c['codigoCorreo']!.text);
      if (!mounted) return;
      _temporizador?.cancel();
      setState(() {
        _idVerificacion = id;
        _correoVerificado = _t('correo').toLowerCase();
      });
    } on ApiException catch (e) {
      if (mounted) setState(() => _errorCorreo = e.mensaje);
    } finally {
      if (mounted) setState(() => _procesandoCorreo = false);
    }
  }

  Future<void> _leerDocumento(String id) async {
    var legales = _legales;
    if (legales == null) {
      try {
        legales = await _servicio.legales();
        if (mounted) setState(() => _legales = legales);
      } on ApiException catch (e) {
        _aviso('No se pudo cargar el documento: ${e.mensaje}');
        return;
      }
    }
    if (!mounted) return;
    final acepto = await mostrarDocumentoLegal(context, legales[id]!);
    if (acepto == true && mounted) {
      setState(() => id == 'terminos' ? _aceptaTerminos = true : _aceptaPrivacidad = true);
    }
  }

  Future<void> _calcularCurp() async {
    if (c['nombre']!.text.trim().isEmpty || _fechaNacimiento == null || _sexo == null || _entidad == null) {
      _aviso('Completa primero tus datos personales');
      return;
    }
    setState(() => _calculando = true);
    try {
      final r = await _servicio.calcularCurp({
        'nombre': c['nombre']!.text.trim(),
        'segundoNombre': c['segundoNombre']!.text.trim(),
        'apellidoPaterno': c['apellidoPaterno']!.text.trim(),
        'apellidoMaterno': c['apellidoMaterno']!.text.trim(),
        'fechaNacimiento': _iso(_fechaNacimiento!),
        'sexo': _sexo,
        'entidadNacimiento': _entidad,
      });
      c['curp']!.text = r['curp'];
      c['rfc']!.text = r['rfc'];
      setState(() => _notaCurp = r['nota']);
    } on ApiException catch (e) {
      _aviso(e.erroresPorCampo.isNotEmpty ? e.erroresPorCampo.values.join(' · ') : e.mensaje);
    } finally {
      if (mounted) setState(() => _calculando = false);
    }
  }

  Future<void> _buscarCp(String cp) async {
    if (_pais != 'MX' || cp.length != 5 || cp == _ultimoCp) return;
    _ultimoCp = cp;
    setState(() => _mensajeCp = 'Buscando código postal…');
    try {
      final info = await _servicio.codigoPostal(cp);
      setState(() {
        _estado = _cat!.estados.where((e) => e.nombre == info.estado).firstOrNull?.nombre;
        if (info.municipio.isNotEmpty) c['municipio']!.text = info.municipio;
        _colonias = info.colonias;
        c['colonia']!.text = info.colonias.length == 1 ? info.colonias.first : '';
        _mensajeCp = '✓ ${info.municipio.isNotEmpty ? '${info.municipio}, ' : ''}${info.estado} · ${info.colonias.length} colonia(s)';
      });
    } on ApiException catch (e) {
      setState(() {
        _colonias = [];
        _mensajeCp = e.status == 404 ? 'No encontramos ese código postal: captura los datos manualmente.' : e.mensaje;
      });
    }
  }

  String _iso(DateTime d) => '${d.year}-${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}';
  String _t(String k) => c[k]!.text.trim().replaceAll(RegExp(r'\s+'), ' ');

  Future<void> _registrar() async {
    setState(() {
      _enviando = true;
      _erroresServidor = {};
    });
    final correo = _t('correo').toLowerCase();
    final password = c['password']!.text;
    try {
      final r = await _servicio.registrar({
        'nombre': _t('nombre'), 'segundoNombre': _t('segundoNombre'), 'apellidoPaterno': _t('apellidoPaterno'),
        'apellidoMaterno': _t('apellidoMaterno'), 'fechaNacimiento': _iso(_fechaNacimiento!), 'curp': _t('curp').toUpperCase(),
        'rfc': _t('rfc').toUpperCase(), 'sexo': _sexo, 'nacionalidad': _nacionalidad, 'entidadNacimiento': _entidad,
        'estadoCivil': _estadoCivil, 'correo': correo, 'telefonoMovil': _t('telefonoMovil'), 'telefonoAlterno': _t('telefonoAlterno'),
        'domicilio': {
          'calle': _t('calle'), 'numeroExterior': _t('numeroExterior'), 'numeroInterior': _t('numeroInterior'),
          'colonia': _t('colonia'), 'municipio': _t('municipio'), 'estado': _pais == 'MX' ? _estado : _t('estadoTexto'),
          'codigoPostal': _t('codigoPostal'), 'pais': _pais,
        },
        'sectorLaboral': _sector, 'ocupacion': _puesto, 'empresa': _t('empresa'),
        'ingresoMensual': double.parse(c['ingresoMensual']!.text),
        'rangoIngreso': _rango, 'password': password, 'confirmarPassword': c['confirmarPassword']!.text,
        'pin': c['pin']!.text, 'aceptaTerminos': _aceptaTerminos, 'aceptaPrivacidad': _aceptaPrivacidad,
        'idVerificacionCorreo': _idVerificacion,
      });
      if (!mounted) return;
      _aviso('¡Cuenta ${r['cuenta']['numeroCuenta']} creada! Verifica tu identidad con el código.');
      await _iniciarSesion(correo, password);
    } on ApiException catch (e) {
      final errores = e.erroresPorCampo;
      setState(() {
        _erroresServidor = errores;
        if (errores.isNotEmpty) _paso = _pasoDeCampo(errores.keys.first);
        // Si el comprobante del correo venció o ya se usó, se pide verificar de nuevo.
        if (errores.containsKey('correo') || errores.containsKey('idVerificacionCorreo')) {
          _idVerificacion = null;
          _correoVerificado = null;
          _envioCorreo = null;
          _errorCorreo = errores['correo'] ?? errores['idVerificacionCorreo'];
        }
      });
      WidgetsBinding.instance.addPostFrameCallback((_) => _formularios[_paso].currentState?.validate());
      _aviso(e.mensaje);
    } finally {
      if (mounted) setState(() => _enviando = false);
    }
  }

  Future<void> _iniciarSesion(String correo, String password) async {
    try {
      final desafio = await _auth.login(correo, password);
      if (!mounted) return;
      Navigator.of(context).pushReplacement(MaterialPageRoute(builder: (_) => OtpScreen(desafio: desafio)));
    } on ApiException catch (e) {
      if (!mounted) return;
      if (e.sesionActivaEnOtroDispositivo) {
        final desafio = await showDialog<DesafioOtp>(
          context: context,
          barrierDismissible: false,
          builder: (_) => SesionActivaDialog(
            sesion: SesionActiva.fromJson(Map<String, dynamic>.from(e.datos ?? {}), e.mensaje),
            onConfirmar: () => _auth.forzarCierreSesion(correo, password),
          ),
        );
        if (desafio != null && mounted) {
          Navigator.of(context).pushReplacement(MaterialPageRoute(builder: (_) => OtpScreen(desafio: desafio)));
        }
      } else {
        _aviso(e.mensaje);
        Navigator.of(context).pop();
      }
    }
  }

  // ------------------------------------------------------------------ UI

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Crear cuenta')),
      body: SafeArea(
        child: _cat == null
            ? Center(child: _errorCatalogos != null ? Text('No se pudieron cargar los catálogos: $_errorCatalogos') : const CircularProgressIndicator())
            : Center(
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 560),
                  child: Column(children: [
                    Padding(
                      padding: const EdgeInsets.fromLTRB(20, 4, 20, 8),
                      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                        Text('Paso ${_paso + 1} de 7 · ${_titulos[_paso]}', style: const TextStyle(fontWeight: FontWeight.w700)),
                        const SizedBox(height: 8),
                        ClipRRect(
                          borderRadius: BorderRadius.circular(8),
                          child: LinearProgressIndicator(value: (_paso + 1) / 7, minHeight: 8, backgroundColor: Colors.white70),
                        ),
                      ]),
                    ),
                    Expanded(
                      child: SingleChildScrollView(
                        padding: const EdgeInsets.fromLTRB(16, 4, 16, 16),
                        child: Vidrio(child: Form(key: _formularios[_paso], child: _contenidoPaso())),
                      ),
                    ),
                    Padding(
                      padding: const EdgeInsets.fromLTRB(16, 0, 16, 16),
                      child: Row(children: [
                        if (_paso > 0)
                          Expanded(child: OutlinedButton(onPressed: _enviando ? null : () => setState(() => _paso--), child: const Text('Anterior'))),
                        if (_paso > 0) const SizedBox(width: 12),
                        Expanded(
                          flex: 2,
                          child: FilledButton(
                            onPressed: _enviando ? null : (_paso == 6 ? _registrar : _siguiente),
                            style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(50)),
                            child: Text(_paso == 6 ? (_enviando ? 'Registrando…' : 'Crear mi cuenta') : 'Continuar'),
                          ),
                        ),
                      ]),
                    ),
                  ]),
                ),
              ),
      ),
    );
  }

  Widget _contenidoPaso() => switch (_paso) {
        0 => _personales(),
        1 => _identidad(),
        2 => _contacto(),
        3 => _domicilio(),
        4 => _laboral(),
        5 => _acceso(),
        _ => _revision(),
      };

  Widget _campo(String k, String etiqueta, String ayuda, String? Function(String?) validador,
      {int? max, TextInputType? teclado, List<TextInputFormatter>? filtros, bool oculto = false, Widget? sufijo,
      TextCapitalization mayus = TextCapitalization.none, String? campoServidor, ValueChanged<String>? alCambiar,
      Iterable<String>? autofill}) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: TextFormField(
        controller: c[k],
        maxLength: max,
        keyboardType: teclado,
        inputFormatters: filtros,
        obscureText: oculto,
        textCapitalization: mayus,
        onChanged: alCambiar,
        autofillHints: autofill,
        autovalidateMode: AutovalidateMode.onUserInteraction,
        decoration: InputDecoration(labelText: etiqueta, helperText: ayuda, helperMaxLines: 2, errorMaxLines: 3, suffixIcon: sufijo),
        validator: (v) => validador(v) ?? _srv(campoServidor ?? k),
      ),
    );
  }

  static final _soloLetras = FilteringTextInputFormatter.allow(RegExp(r'[A-Za-zÁÉÍÓÚÜÑáéíóúüñ ]'));
  static final _soloDigitos = FilteringTextInputFormatter.digitsOnly;

  Widget _selector<T>(String etiqueta, T? valor, List<DropdownMenuItem<T>> items, ValueChanged<T?> onChanged, String error, {String? ayuda, Key? key}) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: DropdownButtonFormField<T>(
        key: key,
        initialValue: valor,
        autovalidateMode: AutovalidateMode.onUserInteraction,
        isExpanded: true,
        items: items,
        onChanged: onChanged,
        decoration: InputDecoration(labelText: etiqueta, helperText: ayuda),
        validator: (v) => v == null ? error : null,
      ),
    );
  }

  List<DropdownMenuItem<String>> _itemsPaises() => [
        for (final p in _cat!.paises)
          DropdownMenuItem(
            value: p.clave,
            child: Row(children: [
              Image.network(p.bandera, width: 22, height: 15, errorBuilder: (_, _, _) => const SizedBox(width: 22)),
              const SizedBox(width: 8),
              Expanded(child: Text(p.nombre, overflow: TextOverflow.ellipsis)),
            ]),
          ),
      ];

  Widget _personales() {
    final cat = _cat!;
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      _campo('nombre', 'Nombre', Ayuda.nombre, (v) => validarNombre(v, 'El nombre'), max: 50, filtros: [_soloLetras], mayus: TextCapitalization.words),
      _campo('segundoNombre', 'Segundo nombre (opcional)', Ayuda.segundoNombre, (v) => validarNombre(v, 'El segundo nombre', opcional: true), max: 50, filtros: [_soloLetras], mayus: TextCapitalization.words),
      _campo('apellidoPaterno', 'Apellido paterno', Ayuda.nombre, (v) => validarNombre(v, 'El apellido paterno'), max: 50, filtros: [_soloLetras], mayus: TextCapitalization.words),
      _campo('apellidoMaterno', 'Apellido materno', Ayuda.nombre, (v) => validarNombre(v, 'El apellido materno'), max: 50, filtros: [_soloLetras], mayus: TextCapitalization.words),
      Padding(
        padding: const EdgeInsets.only(bottom: 12),
        child: FormField<DateTime>(
          autovalidateMode: AutovalidateMode.onUserInteraction,
          validator: (_) {
            if (_fechaNacimiento == null) return 'La fecha de nacimiento es obligatoria';
            final e = edad(_fechaNacimiento!);
            if (e < 18) return 'Debes ser mayor de edad (tienes $e años)';
            if (e > 120) return 'La fecha no puede ser de hace más de 120 años';
            return _srv('fechaNacimiento');
          },
          builder: (estado) => InkWell(
            onTap: () async {
              final hoy = DateTime.now();
              final limite = DateTime(hoy.year - 18, hoy.month, hoy.day);
              final f = await showDatePicker(
                context: context,
                initialDate: _fechaNacimiento ?? DateTime(hoy.year - 25),
                firstDate: DateTime(hoy.year - 120),
                lastDate: limite,
                helpText: 'Fecha de nacimiento (18+)',
              );
              if (f != null) {
                setState(() => _fechaNacimiento = f);
                estado.didChange(f);
              }
            },
            child: InputDecorator(
              decoration: InputDecoration(labelText: 'Fecha de nacimiento', helperText: Ayuda.fecha, errorText: estado.errorText, suffixIcon: const Icon(Icons.calendar_month)),
              child: Text(_fechaNacimiento == null ? 'Selecciona…' : _iso(_fechaNacimiento!)),
            ),
          ),
        ),
      ),
      _selector('Sexo', _sexo, [for (final s in cat.sexos) DropdownMenuItem(value: s.clave, child: Text(s.nombre))], (v) => setState(() => _sexo = v), 'Selecciona el sexo', ayuda: 'Como aparece en tu CURP'),
      _selector('Estado civil', _estadoCivil, [for (final s in cat.estadosCiviles) DropdownMenuItem(value: s.clave, child: Text(s.nombre))], (v) => setState(() => _estadoCivil = v), 'Selecciona el estado civil'),
      _selector('Nacionalidad', _nacionalidad, _itemsPaises(), (v) => setState(() => _nacionalidad = v ?? 'MX'), 'Selecciona la nacionalidad', ayuda: 'Catálogo de ${cat.paises.length} países'),
      _selector('Entidad de nacimiento', _entidad, [for (final s in cat.entidadesNacimiento) DropdownMenuItem(value: s.clave, child: Text('${s.nombre} (${s.clave})', overflow: TextOverflow.ellipsis))], (v) => setState(() => _entidad = v), 'Selecciona la entidad de nacimiento', ayuda: 'Necesaria para la CURP'),
    ]);
  }

  Widget _identidad() {
    final curp = c['curp']!.text;
    final verificador = curp.length == 18 && Rx.curp.hasMatch(curp) ? digitoCurp(curp.substring(0, 17)) == curp[17] : null;
    final mayus = FilteringTextInputFormatter.allow(RegExp(r'[A-Za-zÑñ&0-9]'));
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      Card(
        child: ListTile(
          leading: const IconoCuadro(Icons.auto_fix_high),
          title: const Text('Calcular CURP y RFC', style: TextStyle(fontWeight: FontWeight.w700)),
          subtitle: const Text('Con los algoritmos oficiales de RENAPO y el SAT'),
          trailing: _calculando ? const SizedBox(width: 22, height: 22, child: CircularProgressIndicator(strokeWidth: 2)) : const Icon(Icons.chevron_right),
          onTap: _calculando ? null : _calcularCurp,
        ),
      ),
      if (_notaCurp != null) Padding(padding: const EdgeInsets.symmetric(vertical: 8), child: Text(_notaCurp!, style: const TextStyle(fontSize: 12, color: Paleta.sutil))),
      const SizedBox(height: 8),
      _campo('curp', 'CURP', Ayuda.curp, (v) => validarCurp(v, fecha: _fechaNacimiento, sexo: _sexo, entidad: _entidad), max: 18, filtros: [mayus, _Mayusculas()]),
      if (verificador != null)
        Padding(
          padding: const EdgeInsets.only(bottom: 10),
          child: Text(verificador ? '✓ El dígito verificador es correcto' : '✕ El dígito verificador no coincide',
              style: TextStyle(color: verificador ? Colors.green.shade700 : Theme.of(context).colorScheme.error, fontWeight: FontWeight.w600)),
        ),
      _campo('rfc', 'RFC', Ayuda.rfc, (v) => validarRfc(v, fecha: _fechaNacimiento), max: 13, filtros: [mayus, _Mayusculas()]),
    ]);
  }

  Widget _contacto() => Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        _campo('correo', 'Correo electrónico', _correoEstaVerificado ? '✓ Correo verificado' : Ayuda.correo, (v) {
          final s = (v ?? '').trim();
          if (s.isEmpty) return 'El correo es obligatorio';
          if (s.length > 100) return 'Máximo 100 caracteres';
          return Rx.correo.hasMatch(s) ? null : 'Formato no válido (nombre@dominio.com)';
        }, max: 100, teclado: TextInputType.emailAddress, alCambiar: _alCambiarCorreo, autofill: const [AutofillHints.email]),
        if (!_correoEstaVerificado) _verificacionCorreo(),
        _campo('telefonoMovil', 'Teléfono móvil', Ayuda.telefono, (v) => Rx.telefono.hasMatch(v ?? '') ? null : 'Debe tener exactamente 10 dígitos',
            max: 10, teclado: TextInputType.phone, filtros: [_soloDigitos]),
        _campo('telefonoAlterno', 'Teléfono alternativo (opcional)', Ayuda.telefonoAlterno, (v) {
          if ((v ?? '').isEmpty) return null;
          if (!Rx.telefono.hasMatch(v!)) return 'Debe tener exactamente 10 dígitos';
          return v == c['telefonoMovil']!.text ? 'Debe ser distinto al móvil' : null;
        }, max: 10, teclado: TextInputType.phone, filtros: [_soloDigitos]),
      ]);

  Widget _domicilio() {
    final cat = _cat!;
    final mx = _pais == 'MX';
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      _selector('País', _pais, _itemsPaises(), (v) => setState(() {
        _pais = v ?? 'MX';
        _ultimoCp = '';
      }), 'Selecciona el país'),
      Padding(
        padding: const EdgeInsets.only(bottom: 12),
        child: TextFormField(
          controller: c['codigoPostal'],
          maxLength: 5,
          keyboardType: TextInputType.number,
          inputFormatters: [_soloDigitos],
          autovalidateMode: AutovalidateMode.onUserInteraction,
          onChanged: _buscarCp,
          decoration: InputDecoration(labelText: 'Código postal', helperText: _mensajeCp ?? Ayuda.cp, helperMaxLines: 2),
          validator: (v) => Rx.cp.hasMatch(v ?? '') ? _srv('domicilio.codigoPostal') : 'Debe tener exactamente 5 dígitos',
        ),
      ),
      if (mx)
        _selector('Estado', _estado, [for (final e in cat.estados) DropdownMenuItem(value: e.nombre, child: Text(e.nombre))], (v) => setState(() => _estado = v), 'Selecciona el estado', ayuda: 'Se llena con el código postal', key: ValueKey('estado-$_ultimoCp-$_estado'))
      else
        _campo('estadoTexto', 'Estado o provincia', Ayuda.texto100, (v) => validarLargo(v, 'El estado', 2, 60), max: 60, campoServidor: 'domicilio.estado'),
      _campo('municipio', 'Municipio o alcaldía', Ayuda.texto100, (v) => validarLargo(v, 'El municipio', 2, 100, patron: Rx.texto), max: 100, campoServidor: 'domicilio.municipio'),
      if (_colonias.length > 1)
        _selector<String>('Colonia', _colonias.contains(c['colonia']!.text) ? c['colonia']!.text : null,
            [for (final col in _colonias) DropdownMenuItem(value: col, child: Text(col, overflow: TextOverflow.ellipsis))],
            (v) => c['colonia']!.text = v ?? '', 'Selecciona tu colonia', ayuda: 'Colonias de tu código postal', key: ValueKey('colonia-$_ultimoCp'))
      else
        _campo('colonia', 'Colonia', Ayuda.texto100, (v) => validarLargo(v, 'La colonia', 2, 100, patron: Rx.texto), max: 100, campoServidor: 'domicilio.colonia'),
      _campo('calle', 'Calle', Ayuda.texto100, (v) => validarLargo(v, 'La calle', 2, 100, patron: Rx.texto), max: 100, campoServidor: 'domicilio.calle'),
      _campo('numeroExterior', 'Número exterior', Ayuda.numero, (v) => Rx.numero.hasMatch((v ?? '').trim()) ? null : '1 a 10 caracteres (letras, números, guion o /)', max: 10, campoServidor: 'domicilio.numeroExterior'),
      _campo('numeroInterior', 'Número interior (opcional)', Ayuda.numero, (v) => (v ?? '').trim().isEmpty || Rx.numero.hasMatch(v!.trim()) ? null : '1 a 10 caracteres', max: 10, campoServidor: 'domicilio.numeroInterior'),
    ]);
  }

  Widget _laboral() {
    final cat = _cat!;
    final rango = cat.rango(_rango);
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      _selector('Sector', _sector, [for (final s in cat.sectoresLaborales) DropdownMenuItem(value: s.clave, child: Text(s.nombre, overflow: TextOverflow.ellipsis))],
          (v) => setState(() {
                _sector = v;
                if (!(cat.sector(v)?.puestos.contains(_puesto) ?? false)) _puesto = null;
              }), 'Selecciona el sector en el que trabajas', ayuda: 'Catálogo de sectores económicos (INEGI)'),
      _selector('Puesto', _puesto, [for (final p in cat.sector(_sector)?.puestos ?? const <String>[]) DropdownMenuItem(value: p, child: Text(p, overflow: TextOverflow.ellipsis))],
          (v) => setState(() => _puesto = v), _sector == null ? 'Primero elige el sector' : 'Selecciona tu puesto',
          ayuda: _sector == null ? 'Elige primero el sector' : '${cat.sector(_sector)!.puestos.length} puestos del sector', key: ValueKey('puesto-$_sector')),
      _campo('empresa', 'Empresa', 'Si trabajas por tu cuenta escribe "Independiente"', (v) => validarLargo(v, 'La empresa', 2, 100, patron: Rx.empresa), max: 100),
      _selector('Rango de ingreso mensual', _rango, [for (final r in cat.rangosIngreso) DropdownMenuItem(value: r.clave, child: Text(r.nombre))],
          (v) => setState(() => _rango = v), 'Selecciona el rango de ingreso', ayuda: 'Catálogo de rangos'),
      _campo('ingresoMensual', 'Ingreso mensual exacto', rango == null ? 'Mayor a cero' : 'Entre ${dinero(rango.minimo)} y ${dinero(rango.maximo)}',
          (v) => validarIngreso(v, rango), teclado: const TextInputType.numberWithOptions(decimal: true),
          filtros: [FilteringTextInputFormatter.allow(RegExp(r'^\d{0,7}(\.\d{0,2})?'))]),
    ]);
  }

  Widget _acceso() {
    final p = c['password']!.text;
    final cumplidas = reglasPassword.where((r) => r.ok(p)).length;
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      _campo('password', 'Contraseña', Ayuda.password, (v) => reglasPassword.every((r) => r.ok(v ?? '')) ? null : 'La contraseña no cumple todos los requisitos',
          max: 64, oculto: !_verPassword,
          sufijo: IconButton(
            tooltip: _verPassword ? 'Ocultar' : 'Mostrar',
            icon: Icon(_verPassword ? Icons.visibility_off : Icons.visibility),
            onPressed: () => setState(() => _verPassword = !_verPassword),
          )),
      ClipRRect(
        borderRadius: BorderRadius.circular(6),
        child: LinearProgressIndicator(
          value: cumplidas / reglasPassword.length,
          minHeight: 8,
          backgroundColor: Colors.white70,
          color: cumplidas == reglasPassword.length ? Colors.green : (cumplidas >= 4 ? Colors.orange : Colors.red),
        ),
      ),
      const SizedBox(height: 8),
      for (final r in reglasPassword)
        Row(children: [
          Icon(r.ok(p) ? Icons.check_circle : Icons.radio_button_unchecked, size: 18, color: r.ok(p) ? Colors.green.shade700 : Paleta.sutil),
          const SizedBox(width: 6),
          Text(r.texto, style: TextStyle(color: r.ok(p) ? Colors.green.shade800 : Paleta.sutil, fontSize: 13)),
        ]),
      const SizedBox(height: 14),
      _campo('confirmarPassword', 'Confirmar contraseña', 'Escríbela de nuevo', (v) => v == c['password']!.text ? null : 'Las contraseñas no coinciden', max: 64, oculto: !_verPassword),
      _campo('pin', 'PIN para pagar', Ayuda.pin, (v) => Rx.pin.hasMatch(v ?? '') ? null : 'El PIN debe tener exactamente 4 dígitos',
          max: 4, oculto: true, teclado: TextInputType.number, filtros: [_soloDigitos]),
      _casillaLegal('terminos', _aceptaTerminos, 'los términos y condiciones', ' de PagoFácil.', (v) => setState(() => _aceptaTerminos = v)),
      _casillaLegal('privacidad', _aceptaPrivacidad, 'el aviso de privacidad',
          ' y consiento el tratamiento de mis datos personales y patrimoniales para abrir mi cuenta.', (v) => setState(() => _aceptaPrivacidad = v)),
    ]);
  }

  Widget _casillaLegal(String id, bool valor, String enlace, String resto, ValueChanged<bool> onChanged) {
    final error = _srv(id == 'terminos' ? 'aceptaTerminos' : 'aceptaPrivacidad');
    return Padding(
      padding: const EdgeInsets.only(top: 4),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Checkbox(value: valor, onChanged: (v) => onChanged(v ?? false)),
          Expanded(
            child: Padding(
              padding: const EdgeInsets.only(top: 12),
              child: Wrap(children: [
                const Text('He leído y acepto '),
                InkWell(
                  onTap: () => _leerDocumento(id),
                  child: Text(enlace, style: const TextStyle(color: Paleta.primarioOscuro, fontWeight: FontWeight.w700, decoration: TextDecoration.underline)),
                ),
                Text(resto),
              ]),
            ),
          ),
        ]),
        if (error != null) Padding(padding: const EdgeInsets.only(left: 12), child: Text(error, style: TextStyle(color: Theme.of(context).colorScheme.error, fontSize: 12))),
      ]),
    );
  }

  Widget _verificacionCorreo() {
    final codigo = c['codigoCorreo']!.text;
    return Container(
      margin: const EdgeInsets.only(bottom: 14),
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(color: Colors.white.withValues(alpha: .6), borderRadius: BorderRadius.circular(16), border: Border.all(color: Colors.white)),
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        if (_envioCorreo == null) ...[
          const Text('Te enviaremos un código de 6 dígitos para confirmar que el correo es tuyo.', style: TextStyle(color: Paleta.sutil, fontSize: 13)),
          const SizedBox(height: 10),
          FilledButton.icon(
            onPressed: _procesandoCorreo ? null : _enviarCodigoCorreo,
            icon: const Icon(Icons.mark_email_read_outlined),
            label: Text(_procesandoCorreo ? 'Enviando…' : 'Enviar código'),
          ),
        ] else ...[
          Text('${_mensajeCorreo ?? 'Escribe el código que enviamos a ${_envioCorreo!['destino']}'}. Revisa también tu carpeta de spam.',
              style: const TextStyle(color: Paleta.sutil, fontSize: 13)),
          if (_envioCorreo!['codigoDemo'] != null)
            Padding(padding: const EdgeInsets.only(top: 6), child: Text('Servidor de pruebas sin correo — código: ${_envioCorreo!['codigoDemo']}')),
          const SizedBox(height: 10),
          TextField(
            controller: c['codigoCorreo'],
            keyboardType: TextInputType.number,
            maxLength: 6,
            autofillHints: const [AutofillHints.oneTimeCode],
            inputFormatters: [_soloDigitos],
            textAlign: TextAlign.center,
            style: const TextStyle(fontSize: 22, letterSpacing: 8, fontWeight: FontWeight.w700),
            decoration: const InputDecoration(labelText: 'Código de verificación', counterText: ''),
            onSubmitted: (_) => _confirmarCodigoCorreo(),
          ),
          const SizedBox(height: 8),
          Row(children: [
            Expanded(
              child: FilledButton(
                onPressed: _procesandoCorreo || codigo.length != 6 ? null : _confirmarCodigoCorreo,
                child: Text(_procesandoCorreo ? 'Verificando…' : 'Verificar'),
              ),
            ),
            const SizedBox(width: 8),
            TextButton(
              onPressed: _procesandoCorreo || _espera > 0 ? null : _enviarCodigoCorreo,
              child: Text(_espera > 0 ? 'Reenviar en $_espera s' : 'Reenviar'),
            ),
          ]),
        ],
        if (_errorCorreo != null)
          Padding(padding: const EdgeInsets.only(top: 8), child: Text(_errorCorreo!, style: TextStyle(color: Theme.of(context).colorScheme.error, fontWeight: FontWeight.w600))),
      ]),
    );
  }

  Widget _revision() {
    final cat = _cat!;
    String nombreDe(List<dynamic> lista, String? clave) => lista.where((e) => e.clave == clave).firstOrNull?.nombre ?? '';
    Widget fila(String k, String v) => Padding(
          padding: const EdgeInsets.symmetric(vertical: 5),
          child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
            SizedBox(width: 110, child: Text(k, style: const TextStyle(color: Paleta.sutil))),
            Expanded(child: Text(v, style: const TextStyle(fontWeight: FontWeight.w600))),
          ]),
        );
    return Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
      fila('Nombre', [_t('nombre'), _t('segundoNombre'), _t('apellidoPaterno'), _t('apellidoMaterno')].where((s) => s.isNotEmpty).join(' ')),
      fila('Nacimiento', '${_fechaNacimiento == null ? '' : _iso(_fechaNacimiento!)} · ${nombreDe(cat.entidadesNacimiento, _entidad)}'),
      fila('Sexo', nombreDe(cat.sexos, _sexo)),
      fila('Estado civil', nombreDe(cat.estadosCiviles, _estadoCivil)),
      fila('Nacionalidad', cat.nombrePais(_nacionalidad)),
      fila('CURP', _t('curp').toUpperCase()),
      fila('RFC', _t('rfc').toUpperCase()),
      fila('Contacto', '${_t('correo')} ✓ · ${_t('telefonoMovil')}'),
      fila('Domicilio', '${_t('calle')} ${_t('numeroExterior')}, ${_t('colonia')}, ${_t('municipio')}, ${_pais == 'MX' ? _estado ?? '' : _t('estadoTexto')}, CP ${_t('codigoPostal')}'),
      fila('Empleo', '${_puesto ?? ''} en ${_t('empresa')} · ${cat.sector(_sector)?.nombre ?? ''}'),
      fila('Ingreso', '${dinero(double.tryParse(c['ingresoMensual']!.text))} (${cat.rango(_rango)?.nombre ?? ''})'),
      const SizedBox(height: 10),
      const Text('Al confirmar se abrirá una cuenta bancaria ACTIVA con número único y un usuario de acceso con tu correo.',
          style: TextStyle(color: Paleta.sutil, fontSize: 13)),
    ]);
  }
}

/// Convierte a mayúsculas mientras se escribe (CURP y RFC).
class _Mayusculas extends TextInputFormatter {
  @override
  TextEditingValue formatEditUpdate(TextEditingValue anterior, TextEditingValue nuevo) =>
      nuevo.copyWith(text: nuevo.text.toUpperCase());
}
