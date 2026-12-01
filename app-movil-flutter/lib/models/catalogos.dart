/// Catálogos del registro de clientes (los entrega el backend en /api/catalogos).
class ItemCatalogo {
  final String clave;
  final String nombre;
  const ItemCatalogo(this.clave, this.nombre);
  ItemCatalogo.fromJson(Map<String, dynamic> j) : clave = j['clave'], nombre = j['nombre'];
}

class RangoIngreso {
  final String clave;
  final String nombre;
  final double minimo;
  final double maximo;
  RangoIngreso.fromJson(Map<String, dynamic> j)
    : clave = j['clave'],
      nombre = j['nombre'],
      minimo = (j['minimo'] as num).toDouble(),
      maximo = (j['maximo'] as num).toDouble();
}

class Pais {
  final String clave;
  final String nombre;
  final String bandera;
  Pais.fromJson(Map<String, dynamic> j) : clave = j['clave'], nombre = j['nombre'], bandera = j['bandera'];
}

class Catalogos {
  final List<ItemCatalogo> sexos;
  final List<ItemCatalogo> estadosCiviles;
  final List<ItemCatalogo> estados;
  final List<ItemCatalogo> entidadesNacimiento;
  final List<RangoIngreso> rangosIngreso;
  final List<SectorLaboral> sectoresLaborales;
  final List<Pais> paises;

  Catalogos({
    required this.sexos,
    required this.estadosCiviles,
    required this.estados,
    required this.entidadesNacimiento,
    required this.rangosIngreso,
    required this.sectoresLaborales,
    required this.paises,
  });

  static List<ItemCatalogo> _items(dynamic l) => ((l as List?) ?? []).map((e) => ItemCatalogo.fromJson(e)).toList();

  factory Catalogos.fromJson(Map<String, dynamic> g, List<dynamic> paises) => Catalogos(
    sexos: _items(g['sexos']),
    estadosCiviles: _items(g['estadosCiviles']),
    estados: _items(g['estados']),
    entidadesNacimiento: _items(g['entidadesNacimiento']),
    rangosIngreso: ((g['rangosIngreso'] as List?) ?? []).map((e) => RangoIngreso.fromJson(e)).toList(),
    sectoresLaborales: ((g['sectoresLaborales'] as List?) ?? []).map((e) => SectorLaboral.fromJson(e)).toList(),
    paises: paises.map((e) => Pais.fromJson(e)).toList(),
  );

  SectorLaboral? sector(String? clave) => sectoresLaborales.where((s) => s.clave == clave).firstOrNull;
  RangoIngreso? rango(String? clave) => rangosIngreso.where((r) => r.clave == clave).firstOrNull;
  String nombrePais(String? c) => paises.where((p) => p.clave == c).firstOrNull?.nombre ?? (c ?? '');
}

class InfoCodigoPostal {
  final String estado;
  final String municipio;
  final List<String> colonias;
  final String fuente;
  InfoCodigoPostal.fromJson(Map<String, dynamic> j)
    : estado = j['estado'] ?? '',
      municipio = j['municipio'] ?? '',
      colonias = ((j['colonias'] as List?) ?? []).map((e) => e.toString()).toList(),
      fuente = j['fuente'] ?? '';
}

/// Sector económico con sus puestos de trabajo (catálogo del backend, basado en SINCO/INEGI).
class SectorLaboral {
  final String clave;
  final String nombre;
  final List<String> puestos;
  SectorLaboral.fromJson(Map<String, dynamic> j)
    : clave = j['clave'],
      nombre = j['nombre'],
      puestos = ((j['puestos'] as List?) ?? []).map((e) => e.toString()).toList();
}

/// Términos y condiciones o aviso de privacidad (texto completo que el cliente lee y acepta).
class DocumentoLegal {
  final String id;
  final String titulo;
  final String version;
  final String vigencia;
  final String resumen;
  final List<(String, List<String>)> secciones;
  DocumentoLegal.fromJson(Map<String, dynamic> j)
    : id = j['id'],
      titulo = j['titulo'],
      version = j['version'],
      vigencia = j['vigencia'],
      resumen = j['resumen'] ?? '',
      secciones = ((j['secciones'] as List?) ?? [])
          .map((s) => (s['titulo'].toString(), ((s['parrafos'] as List?) ?? []).map((p) => p.toString()).toList()))
          .toList();
}
