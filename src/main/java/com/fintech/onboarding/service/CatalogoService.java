package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.GestopagoNoDisponibleException;
import com.fintech.onboarding.model.entity.Producto;
import com.fintech.onboarding.model.request.CatalogoRequest;
import com.fintech.onboarding.model.response.CatalogoResponse;
import com.fintech.onboarding.model.response.ProductoResponse;
import com.fintech.onboarding.repository.ProductoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Expone a la Web y a la App el catálogo desde la base de datos.
 * - pagos.proveedor=INTERNO   → productos propios (fuente LOCAL, cargados con import.sql / Supabase).
 * - pagos.proveedor=GESTOPAGO → productos sincronizados de getProductList.do (fuente GESTOPAGO).
 */
@Service
public class CatalogoService {

    private final ProductoRepository productoRepository;
    private final CatalogoGestopagoSync sync;
    private final boolean usaGestopago;

    public CatalogoService(ProductoRepository productoRepository, CatalogoGestopagoSync sync,
                           @Value("${pagos.proveedor:INTERNO}") String proveedor) {
        this.productoRepository = productoRepository;
        this.sync = sync;
        this.usaGestopago = "GESTOPAGO".equalsIgnoreCase(proveedor.trim());
    }

    /** Fuente de productos vigente según el procesador configurado. */
    public String fuenteVigente() {
        if (!usaGestopago) return Producto.FUENTE_LOCAL;
        if (productoRepository.countByFuente(Producto.FUENTE_GESTOPAGO) > 0) return Producto.FUENTE_GESTOPAGO;
        throw new GestopagoNoDisponibleException("El catálogo de Gestopago no está disponible por el momento. "
                + Optional.ofNullable(sync.getUltimoError()).orElse("Intenta más tarde."));
    }

    @Transactional(readOnly = true)
    public CatalogoResponse obtenerCatalogo(CatalogoRequest request) {
        String fuente = fuenteVigente();
        List<Producto> productos = productoRepository.findByFuenteAndActivoTrueOrderByCategoriaAscServicioAscPrecioAsc(fuente);

        String categoria = request.getCategoria() == null ? "" : request.getCategoria().trim();
        String busqueda = request.getBusqueda() == null ? "" : request.getBusqueda().trim().toLowerCase(Locale.ROOT);

        Map<String, List<ProductoResponse>> agrupados = new TreeMap<>();
        productos.stream()
                .filter(p -> categoria.isEmpty() || p.getCategoria().equalsIgnoreCase(categoria))
                .filter(p -> busqueda.isEmpty() || contiene(p.getNombre(), busqueda) || contiene(p.getServicio(), busqueda)
                        || contiene(p.getDescripcion(), busqueda))
                .forEach(p -> agrupados.computeIfAbsent(p.getCategoria(), k -> new ArrayList<>()).add(mapear(p)));

        List<CatalogoResponse.Categoria> categorias = agrupados.entrySet().stream()
                .map(e -> new CatalogoResponse.Categoria(e.getKey(), imagenCategoria(e.getValue()), e.getValue()))
                .toList();
        int total = categorias.stream().mapToInt(c -> c.getProductos().size()).sum();

        boolean gestopago = Producto.FUENTE_GESTOPAGO.equals(fuente);
        return new CatalogoResponse(gestopago ? "GESTOPAGO_API" : "CATALOGO_PAGOFACIL", total,
                gestopago ? sync.getUltimaSincronizacion() : null, null, categorias);
    }

    private static boolean contiene(String texto, String busqueda) {
        return texto != null && texto.toLowerCase(Locale.ROOT).contains(busqueda);
    }

    private static String imagenCategoria(List<ProductoResponse> productos) {
        String tipo = productos.get(0).getTipoReferencia();
        return switch (tipo) {
            case "TELEFONO" -> "/img/recargas.svg";
            case "NINGUNO" -> "/img/entretenimiento.svg";
            default -> "/img/servicios.svg";
        };
    }

    private ProductoResponse mapear(Producto p) {
        return ProductoResponse.builder()
                .idProducto(p.getIdProducto())
                .idServicio(p.getIdServicio())
                .categoria(p.getCategoria())
                .servicio(p.getServicio())
                .nombre(p.getNombre())
                .descripcion(p.getDescripcion())
                .precio(p.getPrecio())
                .comision(p.getComision())
                .montoMinimo(p.getMontoMinimo())
                .montoMaximo(p.getMontoMaximo())
                .montoFijo(p.getPrecio() != null)
                .tipoReferencia(p.getTipoReferencia())
                .urlImagen(p.getUrlImagen())
                .build();
    }
}
