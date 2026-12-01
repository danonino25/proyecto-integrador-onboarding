// Reglas de validación del cliente: las mismas del backend y de la Web.
import '../models/catalogos.dart';

class Rx {
  static final nombre = RegExp(r'^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+( [A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*$');
  static final curp = RegExp(
      r'^[A-Z][AEIOUX][A-Z]{2}\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])[HMX](AS|BC|BS|CC|CL|CM|CS|CH|DF|DG|GT|GR|HG|JC|MC|MN|MS|NT|NL|OC|PL|QT|QR|SP|SL|SR|TC|TS|TL|VZ|YN|ZS|NE)[B-DF-HJ-NP-TV-Z]{3}[A-Z\d]\d$');
  static final rfc = RegExp(r'^[A-ZÑ&]{3,4}\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])[A-Z\d]{2}[A\d]$');
  static final correo = RegExp(r'^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$');
  static final telefono = RegExp(r'^\d{10}$');
  static final cp = RegExp(r'^\d{5}$');
  static final numero = RegExp(r'^[A-Za-z0-9 \-/]{1,10}$');
  static final texto = RegExp(r"^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 .,#'\-/()]+$");
  static final empresa = RegExp(r"^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 .,&'\-/()]+$");
  static final pin = RegExp(r'^\d{4}$');
}

class Ayuda {
  static const nombre = '2 a 50 caracteres · solo letras y espacios';
  static const segundoNombre = 'Opcional · máximo 50 · solo letras';
  static const fecha = 'Debes tener 18 años o más';
  static const curp = '18 caracteres · se valida el dígito verificador';
  static const rfc = '13 caracteres (persona física) · 12 si es moral';
  static const correo = 'Máximo 100 caracteres · será tu usuario';
  static const telefono = 'Exactamente 10 dígitos';
  static const telefonoAlterno = 'Opcional · 10 dígitos · distinto al móvil';
  static const cp = '5 dígitos · completamos estado, municipio y colonias';
  static const texto100 = '2 a 100 caracteres';
  static const numero = '1 a 10: letras, números, guion o /';
  static const password = '8 a 64 con mayúscula, minúscula, número y especial';
  static const pin = '4 dígitos · lo pediremos en cada compra';
}

class ReglaPassword {
  final String texto;
  final bool Function(String) ok;
  const ReglaPassword(this.texto, this.ok);
}

final reglasPassword = <ReglaPassword>[
  ReglaPassword('Entre 8 y 64 caracteres', (p) => p.length >= 8 && p.length <= 64),
  ReglaPassword('Una letra mayúscula', (p) => RegExp(r'[A-Z]').hasMatch(p)),
  ReglaPassword('Una letra minúscula', (p) => RegExp(r'[a-z]').hasMatch(p)),
  ReglaPassword('Un número', (p) => RegExp(r'\d').hasMatch(p)),
  ReglaPassword('Un carácter especial (! # \$ % …)', (p) => RegExp(r'[^A-Za-z0-9\s]').hasMatch(p)),
  ReglaPassword('Sin espacios', (p) => p.isNotEmpty && !RegExp(r'\s').hasMatch(p)),
];

int edad(DateTime f) {
  final h = DateTime.now();
  var e = h.year - f.year;
  if (h.month < f.month || (h.month == f.month && h.day < f.day)) e--;
  return e;
}

String? validarNombre(String? v, String etiqueta, {bool opcional = false}) {
  final s = (v ?? '').trim().replaceAll(RegExp(r'\s+'), ' ');
  if (s.isEmpty) return opcional ? null : '$etiqueta es obligatorio';
  if (!opcional && s.length < 2) return '$etiqueta: mínimo 2 caracteres (llevas ${s.length})';
  if (s.length > 50) return '$etiqueta: máximo 50 caracteres';
  if (!Rx.nombre.hasMatch(s)) return '$etiqueta: solo letras y espacios';
  return null;
}

String? validarLargo(String? v, String etiqueta, int min, int max, {RegExp? patron}) {
  final s = (v ?? '').trim();
  if (s.length < min || s.length > max) return '$etiqueta: entre $min y $max caracteres';
  if (patron != null && !patron.hasMatch(s)) return '$etiqueta contiene caracteres no permitidos';
  return null;
}

String? validarIngreso(String? v, RangoIngreso? rango) {
  final n = double.tryParse(v ?? '');
  if (n == null || n <= 0) return 'El ingreso mensual debe ser mayor a cero';
  if (!RegExp(r'^\d{1,7}(\.\d{1,2})?$').hasMatch(v!)) return 'Máximo 7 enteros y 2 decimales';
  if (rango != null && (n < rango.minimo || n > rango.maximo)) return 'Debe estar dentro del rango (${rango.nombre})';
  return null;
}

const _diccionario = '0123456789ABCDEFGHIJKLMNÑOPQRSTUVWXYZ';
String digitoCurp(String diecisiete) {
  var suma = 0;
  for (var i = 0; i < 17; i++) {
    suma += _diccionario.indexOf(diecisiete[i]) * (18 - i);
  }
  return '${(10 - (suma % 10)) % 10}';
}

String aammdd(DateTime f) =>
    '${(f.year % 100).toString().padLeft(2, '0')}${f.month.toString().padLeft(2, '0')}${f.day.toString().padLeft(2, '0')}';

String? validarCurp(String? v, {DateTime? fecha, String? sexo, String? entidad}) {
  final c = (v ?? '').toUpperCase();
  if (c.isEmpty) return 'La CURP es obligatoria';
  if (c.length != 18) return 'Debe tener 18 caracteres (llevas ${c.length})';
  if (!Rx.curp.hasMatch(c)) return 'El formato de la CURP no es válido';
  if (digitoCurp(c.substring(0, 17)) != c[17]) return 'El dígito verificador (último carácter) no es correcto';
  if (fecha != null && c.substring(4, 10) != aammdd(fecha)) return 'La fecha de la CURP no coincide con tu fecha de nacimiento';
  if (sexo != null && c[10] != sexo) return 'El sexo de la CURP no coincide';
  if (entidad != null && c.substring(11, 13) != entidad) return 'La entidad de la CURP no coincide';
  return null;
}

String? validarRfc(String? v, {DateTime? fecha}) {
  final r = (v ?? '').toUpperCase();
  if (r.isEmpty) return 'El RFC es obligatorio';
  if (r.length < 12 || r.length > 13) return 'Debe tener 12 o 13 caracteres (llevas ${r.length})';
  if (!Rx.rfc.hasMatch(r)) return 'El formato del RFC no es válido';
  if (fecha != null && r.substring(r.length - 9, r.length - 3) != aammdd(fecha)) return 'La fecha del RFC no coincide con tu fecha de nacimiento';
  return null;
}
