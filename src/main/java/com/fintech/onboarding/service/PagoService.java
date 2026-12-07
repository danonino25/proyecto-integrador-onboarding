package com.fintech.onboarding.service;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.exception.GestopagoNoDisponibleException;
import com.fintech.onboarding.exception.GestopagoSinRespuestaException;
import com.fintech.onboarding.exception.NegocioException;
import com.fintech.onboarding.exception.RecursoNoEncontradoException;
import com.fintech.onboarding.model.entity.Cuenta;
import com.fintech.onboarding.model.entity.Producto;
import com.fintech.onboarding.model.entity.Transaccion;
import com.fintech.onboarding.model.enums.EstadoTransaccion;
import com.fintech.onboarding.model.request.HistorialRequest;
import com.fintech.onboarding.model.request.PagoServicioRequest;
import com.fintech.onboarding.model.response.HistorialResponse;
import com.fintech.onboarding.model.response.PagoServicioResponse;
import com.fintech.onboarding.model.response.TransaccionResponse;
import com.fintech.onboarding.repository.CuentaRepository;
import com.fintech.onboarding.repository.ProductoRepository;
import com.fintech.onboarding.repository.TransaccionRepository;
import com.fintech.onboarding.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Compra de productos: cada intento se envía a la API real de Gestopago (sendTx.do cifrado); no hay simulación.
 * Solo una respuesta CODIGO 01 (o confirmTx "aplicada") convierte la compra en EXITOSA y descuenta el saldo.
 * Cualquier resultado (exitoso, rechazado, sin respuesta o error de comunicación) se notifica al cliente
 * con un ticket por correo que incluye la respuesta de Gestopago.
 */
@Service
public class PagoService {

    private static final Logger log = LoggerFactory.getLogger(PagoService.class);
    private static final DateTimeFormatter HORA_LOCAL = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final CuentaRepository cuentaRepository;
    private final ProductoRepository productoRepository;
    private final TransaccionRepository transaccionRepository;
    private final UsuarioRepository usuarioRepository;
    private final CatalogoService catalogoService;
    private final GestopagoClient gestopago;
    private final NotificacionService notificaciones;

    public PagoService(CuentaRepository cuentaRepository, ProductoRepository productoRepository,
                       TransaccionRepository transaccionRepository, UsuarioRepository usuarioRepository,
                       CatalogoService catalogoService, GestopagoClient gestopago, NotificacionService notificaciones) {
        this.cuentaRepository = cuentaRepository;
        this.productoRepository = productoRepository;
        this.transaccionRepository = transaccionRepository;
        this.usuarioRepository = usuarioRepository;
        this.catalogoService = catalogoService;
        this.gestopago = gestopago;
        this.notificaciones = notificaciones;
    }

    @Transactional
    public PagoServicioResponse procesarPagoServicio(PagoServicioRequest request, UsuarioAutenticado usuarioActual) {
        // 1. Validar que la cuenta exista y pertenezca al usuario de la sesión
        Cuenta cuenta = cuentaRepository.findByNumeroCuenta(request.getNumeroCuenta())
                .orElseThrow(() -> new RecursoNoEncontradoException("La cuenta especificada no existe"));
        if (usuarioActual.idCliente() == null || !cuenta.getCliente().getId().equals(usuarioActual.idCliente())) {
            throw new NegocioException("La cuenta no pertenece al usuario de la sesión");
        }

        // 2. Regla de Negocio: cuenta activa y PIN correcto
        if (!Boolean.TRUE.equals(cuenta.getCliente().getActivo())) {
            throw new NegocioException("El cliente está dado de baja; no puede realizar operaciones");
        }
        if (!cuenta.estaActiva()) {
            throw new NegocioException("La cuenta bancaria se encuentra inactiva");
        }
        if (!cuenta.getPin().equals(request.getPin())) {
            throw new NegocioException("El PIN de seguridad introducido es incorrecto");
        }

        // 3. El producto debe existir en el catálogo vigente de Gestopago
        String fuente = catalogoService.fuenteVigente();
        Producto producto = productoRepository
                .findFirstByIdProductoAndIdServicioAndFuenteAndActivoTrue(request.getIdProducto(), request.getIdServicio(), fuente)
                .orElseThrow(() -> new NegocioException("El producto seleccionado no existe en el catálogo"));
        int tipoFront = tipoFront(producto);
        validarMonto(producto, tipoFront, request.getMontoPago());
        if (tipoFront == 2 && request.getReferencia().isBlank()) {
            throw new NegocioException("La referencia del servicio es obligatoria");
        }

        // 4. Saldo suficiente para el total (importe + comisión)
        BigDecimal comision = tipoFront == 2 && producto.getComision() != null ? producto.getComision() : BigDecimal.ZERO;
        BigDecimal total = request.getMontoPago().add(comision);
        if (cuenta.getSaldo().compareTo(total) < 0) {
            throw new NegocioException("Saldo insuficiente en la cuenta para realizar el pago");
        }

        // 5. Registrar la transacción antes de llamar a Gestopago (UPC único, horaLocal yyyyMMddHHmmss)
        LocalDateTime ahora = LocalDateTime.now();
        Transaccion tx = new Transaccion();
        tx.setUsuario(usuarioRepository.getReferenceById(usuarioActual.idUsuario()));
        tx.setCuenta(cuenta);
        tx.setIdProducto(producto.getIdProducto());
        tx.setIdServicio(producto.getIdServicio());
        tx.setTipoFront(tipoFront);
        tx.setNombreProducto(producto.getNombre());
        tx.setCategoria(producto.getCategoria());
        tx.setTelefono(request.getTelefono());
        tx.setTelefonoGestopago(telefonoGestopago(producto, tipoFront, request.getTelefono()));
        tx.setReferencia(tipoFront == 2 ? request.getReferencia().trim() : request.getTelefono());
        tx.setMonto(request.getMontoPago());
        tx.setComision(comision);
        tx.setTotalCargado(total);
        tx.setUpc(generarUpc());
        tx.setHoraLocal(ahora.format(HORA_LOCAL));
        tx.setUnidad(request.getUnidad());
        tx.setFechaHora(ahora);
        tx.setPlataforma(usuarioActual.plataforma());
        tx.setProcesador("GESTOPAGO");
        tx.setEstado(EstadoTransaccion.PENDIENTE);
        transaccionRepository.save(tx);

        // 6. Enviar a la API real de Gestopago y procesar su respuesta
        try {
            GestopagoXml.RespuestaTx r = gestopago.sendTx(payload(tx));
            aplicarRespuestaSendTx(tx, r);
        } catch (GestopagoSinRespuestaException e) {
            // Sin respuesta de Gestopago: se registra -1 (sin autorización), igual que en sus respuestas de error.
            sinAutorizacion(tx, EstadoTransaccion.PENDIENTE, e.getMessage());
        } catch (GestopagoNoDisponibleException e) {
            sinAutorizacion(tx, EstadoTransaccion.ERROR_COMUNICACION, e.getMessage());
        } catch (IllegalStateException e) { // respuesta que no se pudo interpretar
            sinAutorizacion(tx, EstadoTransaccion.ERROR_COMUNICACION, "Respuesta de Gestopago no válida: " + e.getMessage());
        }

        // 7. Solo una transacción EXITOSA descuenta el saldo
        if (tx.getEstado() == EstadoTransaccion.EXITOSA) {
            cuenta.setSaldo(cuenta.getSaldo().subtract(total));
        }
        log.info("[COMPRA] upc={} producto={} estado={} codigo={}", tx.getUpc(), producto.getIdProducto(), tx.getEstado(), tx.getCodigoRespuesta());

        // 8. Ticket virtual por correo con el resultado del intento y la respuesta de Gestopago
        notificaciones.enviarTicketCompra(NotificacionService.TicketCompra.de(tx, cuenta, false));
        return mapearPago(tx, cuenta);
    }

    /** La API de Gestopago no contestó o falló: código y autorización -1, con la causa técnica tal cual. */
    private static void sinAutorizacion(Transaccion tx, EstadoTransaccion estado, String causa) {
        tx.setEstado(estado);
        tx.setCodigoRespuesta("-1");
        tx.setNumeroAutorizacion("-1");
        tx.setMensajeRespuesta(causa);
    }

    /** Interpreta CODIGO de sendTx: 01 éxito, 82 timeout (pendiente), cualquier otro es rechazo. */
    private void aplicarRespuestaSendTx(Transaccion tx, GestopagoXml.RespuestaTx r) {
        tx.setCodigoRespuesta(r.codigo());
        tx.setMensajeRespuesta(r.texto());
        // NUM_AUTORIZACION tal como lo regresa Gestopago (-1 cuando no autorizó la operación).
        tx.setNumeroAutorizacion(r.numAutorizacion() == null || r.numAutorizacion().isBlank() ? "-1" : r.numAutorizacion());
        if (r.exitosa()) {
            tx.setEstado(EstadoTransaccion.EXITOSA);
            tx.setIdTxGestopago(r.idTx());
            tx.setNumeroAutorizacion(r.numAutorizacion());
            tx.setCodigoCanje(r.pin());
            tx.setInstrucciones(r.leyenda());
        } else if ("82".equals(r.codigo())) {
            tx.setEstado(EstadoTransaccion.PENDIENTE);
        } else {
            tx.setEstado(EstadoTransaccion.RECHAZADA);
        }
    }

    /** Payload exacto que documenta Gestopago; confirmTx debe recibir los mismos valores que sendTx. */
    static Map<String, Object> payload(Transaccion tx) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("idProducto", tx.getIdProducto());
        p.put("idServicio", tx.getIdServicio());
        p.put("telefono", tx.getTelefonoGestopago());
        p.put("horaLocal", tx.getHoraLocal());
        if (tx.getTipoFront() != null && tx.getTipoFront() == 2) {
            p.put("referencia", tx.getReferencia());
            p.put("montoPago", tx.getMonto());
        }
        p.put("upc", tx.getUpc());
        p.put("unidad", tx.getUnidad());
        return p;
    }

    /**
     * Reglas de Gestopago para el campo "telefono":
     * tipoFront 1 → número capturado; tipoFront 2 → "1111111111"; idCatTipoServicio 10/11 → "#1111111111".
     */
    private static String telefonoGestopago(Producto p, int tipoFront, String telefonoCapturado) {
        if (p.getIdCatTipoServicio() != null && GestopagoXml.SERVICIOS_CANJEABLES.contains(p.getIdCatTipoServicio())) {
            return "#1111111111";
        }
        return tipoFront == 2 ? "1111111111" : telefonoCapturado;
    }

    private static int tipoFront(Producto p) {
        if (p.getTipoFront() != null) return p.getTipoFront();
        return p.getPrecio() != null ? 1 : 2;
    }

    private static void validarMonto(Producto producto, int tipoFront, BigDecimal monto) {
        if (tipoFront == 1) {
            if (producto.getPrecio() == null || producto.getPrecio().compareTo(monto) != 0) {
                throw new NegocioException("El importe de " + producto.getNombre() + " debe ser $" + producto.getPrecio());
            }
            return;
        }
        if (producto.getMontoMinimo() != null && monto.compareTo(producto.getMontoMinimo()) < 0) {
            throw new NegocioException("El monto mínimo para " + producto.getNombre() + " es $" + producto.getMontoMinimo());
        }
        if (producto.getMontoMaximo() != null && monto.compareTo(producto.getMontoMaximo()) > 0) {
            throw new NegocioException("El monto máximo para " + producto.getNombre() + " es $" + producto.getMontoMaximo());
        }
    }

    // ------------------------------------------------------------------ Historial

    @Transactional(readOnly = true)
    public HistorialResponse consultarHistorial(HistorialRequest request, UsuarioAutenticado usuarioActual) {
        int pagina = request.getPagina() == null ? 0 : request.getPagina();
        int tamano = request.getTamanoPagina() == null ? 10 : request.getTamanoPagina();

        Page<Transaccion> page = transaccionRepository.findByUsuarioIdAndEstadoOrderByFechaHoraDesc(
                usuarioActual.idUsuario(), EstadoTransaccion.EXITOSA, PageRequest.of(pagina, tamano));

        return new HistorialResponse(pagina, tamano, page.getTotalElements(), page.getTotalPages(),
                page.getContent().stream().map(PagoService::mapearHistorial).toList());
    }

    // ------------------------------------------------------------------ Mapeos

    private static PagoServicioResponse mapearPago(Transaccion tx, Cuenta cuenta) {
        return PagoServicioResponse.builder()
                .idTransaccion(tx.getId())
                .numeroCuenta(cuenta.getNumeroCuenta())
                .upc(tx.getUpc())
                .horaLocal(tx.getHoraLocal())
                .montoPago(tx.getMonto())
                .comision(tx.getComision())
                .totalCargado(tx.getEstado() == EstadoTransaccion.EXITOSA ? tx.getTotalCargado() : BigDecimal.ZERO)
                .saldoRestante(cuenta.getSaldo())
                .estadoTransaccion(tx.getEstado().name())
                .producto(tx.getNombreProducto())
                .referencia(tx.getReferencia())
                .idTxGestopago(tx.getIdTxGestopago())
                .numeroAutorizacion(tx.getNumeroAutorizacion())
                .codigoCanje(tx.getCodigoCanje())
                .instrucciones(tx.getInstrucciones())
                .codigoRespuesta(tx.getCodigoRespuesta())
                .mensajeProveedor(tx.getMensajeRespuesta())
                .procesador(tx.getProcesador())
                .build();
    }

    static TransaccionResponse mapearHistorial(Transaccion t) {
        return TransaccionResponse.builder()
                .idTransaccion(t.getId())
                .fechaHora(t.getFechaHora())
                .horaLocal(t.getHoraLocal())
                .producto(t.getNombreProducto())
                .categoria(t.getCategoria())
                .importe(t.getMonto())
                .comision(t.getComision())
                .totalCargado(t.getTotalCargado())
                .referencia(t.getReferencia())
                .telefono(t.getTelefono())
                .upc(t.getUpc())
                .idTxGestopago(t.getIdTxGestopago())
                .numeroAutorizacion(t.getNumeroAutorizacion())
                .codigoCanje(t.getCodigoCanje())
                .instrucciones(t.getInstrucciones())
                .estado(t.getEstado().name())
                .plataforma(t.getPlataforma().name())
                .procesador(t.getProcesador())
                .build();
    }

    /** UPC alfanumérico de 12 caracteres (Gestopago admite 3 a 15). */
    private static String generarUpc() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random rnd = new SecureRandom();
        StringBuilder sb = new StringBuilder("GP");
        for (int i = 0; i < 10; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
        return sb.toString();
    }
}
