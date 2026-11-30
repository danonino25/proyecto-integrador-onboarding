/// Formatos sin dependencias externas.
String dinero(num? n) {
  if (n == null) return '—';
  final partes = n.toStringAsFixed(2).split('.');
  final entero = partes[0].replaceAllMapped(
    RegExp(r'\B(?=(\d{3})+(?!\d))'),
    (_) => ',',
  );
  return '\$$entero.${partes[1]}';
}

const _meses = [
  'ene',
  'feb',
  'mar',
  'abr',
  'may',
  'jun',
  'jul',
  'ago',
  'sep',
  'oct',
  'nov',
  'dic',
];

String fechaHora(DateTime? f) {
  if (f == null) return '—';
  final h = f.hour.toString().padLeft(2, '0');
  final m = f.minute.toString().padLeft(2, '0');
  return '${f.day} ${_meses[f.month - 1]} ${f.year}, $h:$m';
}

String nombrePlataforma(String p) => p == 'WEB' ? 'la Web' : 'la app móvil';
