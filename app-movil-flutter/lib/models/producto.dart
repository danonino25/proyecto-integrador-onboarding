class Producto {
  final int idProducto;
  final int idServicio;
  final String categoria;
  final String servicio;
  final String nombre;
  final String descripcion;
  final double? precio;
  final double? comision;
  final double? montoMinimo;
  final double? montoMaximo;
  final bool montoFijo;
  final String tipoReferencia; // TELEFONO | REFERENCIA | NINGUNO
  final String? urlImagen;

  Producto.fromJson(Map<String, dynamic> j)
    : idProducto = (j['idProducto'] as num).toInt(),
      idServicio = (j['idServicio'] as num).toInt(),
      categoria = j['categoria'] ?? '',
      servicio = j['servicio'] ?? '',
      nombre = j['nombre'] ?? '',
      descripcion = j['descripcion'] ?? '',
      precio = (j['precio'] as num?)?.toDouble(),
      comision = (j['comision'] as num?)?.toDouble(),
      montoMinimo = (j['montoMinimo'] as num?)?.toDouble(),
      montoMaximo = (j['montoMaximo'] as num?)?.toDouble(),
      montoFijo = j['montoFijo'] == true,
      tipoReferencia = j['tipoReferencia'] ?? 'TELEFONO',
      urlImagen = j['urlImagen'];

  bool get pideReferencia => tipoReferencia == 'REFERENCIA';
  bool get esCanjeable => tipoReferencia == 'NINGUNO';
  double get comisionAplicable => pideReferencia ? (comision ?? 0) : 0;
}

class Categoria {
  final String nombre;
  final String? urlImagen;
  final List<Producto> productos;

  Categoria.fromJson(Map<String, dynamic> j)
    : nombre = j['nombre'] ?? '',
      urlImagen = j['urlImagen'],
      productos = ((j['productos'] as List?) ?? [])
          .map((p) => Producto.fromJson(p))
          .toList();
}

class Catalogo {
  final String fuente;
  final String? aviso;
  final int totalProductos;
  final List<Categoria> categorias;

  Catalogo.fromJson(Map<String, dynamic> j)
    : fuente = j['fuente'] ?? '',
      aviso = j['aviso'],
      totalProductos = (j['totalProductos'] as num?)?.toInt() ?? 0,
      categorias = ((j['categorias'] as List?) ?? [])
          .map((c) => Categoria.fromJson(c))
          .toList();
}
