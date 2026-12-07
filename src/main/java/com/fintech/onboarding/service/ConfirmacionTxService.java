package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.GestopagoNoDisponibleException;
import com.fintech.onboarding.exception.GestopagoSinRespuestaException;
import com.fintech.onboarding.model.entity.Cuenta;
import com.fintech.onboarding.model.entity.Transaccion;
import com.fintech.onboarding.model.enums.EstadoTransaccion;
import com.fintech.onboarding.repository.TransaccionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Resuelve las compras PENDIENTES con confirmTx.do, como indica Gestopago:
 * se ejecuta con los mismos parámetros de sendTx, nunca antes de 62 s y solo dentro de las 24 h siguientes.
 * 06 = aplicada (se vuelve EXITOSA y se cobra), 70 = no aplicada (RECHAZADA, sin cargo).
 */
@Service
public class ConfirmacionTxService {

    private static final Logger log = LoggerFactory.getLogger(ConfirmacionTxService.class);
    private static final int MAX_INTENTOS = 10;

    private final TransaccionRepository transaccionRepository;
    private final GestopagoClient gestopago;
    private final TransactionTemplate tx;
    private final NotificacionService notificaciones;

    public ConfirmacionTxService(TransaccionRepository transaccionRepository, GestopagoClient gestopago, TransactionTemplate tx,
                                 NotificacionService notificaciones) {
        this.transaccionRepository = transaccionRepository;
        this.gestopago = gestopago;
        this.tx = tx;
        this.notificaciones = notificaciones;
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    public void confirmarPendientes() {
        LocalDateTime ahora = LocalDateTime.now();
        List<Long> ids = transaccionRepository
                .findByEstadoAndFechaHoraBetween(EstadoTransaccion.PENDIENTE, ahora.minusHours(24), ahora.minusSeconds(62))
                .stream().filter(t -> t.getIntentosConfirmacion() < MAX_INTENTOS).map(Transaccion::getId).toList();
        ids.forEach(id -> tx.executeWithoutResult(s -> confirmar(id)));
    }

    private void confirmar(Long id) {
        Transaccion t = transaccionRepository.findById(id).orElse(null);
        if (t == null || t.getEstado() != EstadoTransaccion.PENDIENTE) return;
        t.setIntentosConfirmacion(t.getIntentosConfirmacion() + 1);

        try {
            GestopagoXml.RespuestaTx r = gestopago.confirmTx(PagoService.payload(t));
            if ("06".equals(r.codigo()) || "01".equals(r.codigo())) {
                aplicar(t, r.codigo(), r.texto(), r.idTx(), r.numAutorizacion());
            } else if ("70".equals(r.codigo())) {
                t.setEstado(EstadoTransaccion.RECHAZADA);
                t.setCodigoRespuesta(r.codigo());
                t.setMensajeRespuesta(r.texto());
            } else {
                t.setMensajeRespuesta("confirmTx: CODIGO " + r.codigo() + " " + r.texto());
            }
            log.info("[CONFIRMTX] upc={} codigo={} estado={}", t.getUpc(), r.codigo(), t.getEstado());
            if (t.getEstado() != EstadoTransaccion.PENDIENTE) {
                // Resultado definitivo: se envía al cliente un ticket actualizado.
                notificaciones.enviarTicketCompra(NotificacionService.TicketCompra.de(t, t.getCuenta(), true));
            }
        } catch (GestopagoNoDisponibleException | GestopagoSinRespuestaException | IllegalStateException e) {
            log.warn("[CONFIRMTX] upc={} sin respuesta ({}); se reintentará", t.getUpc(), e.getMessage());
        }
    }

    private void aplicar(Transaccion t, String codigo, String texto, String idTx, String autorizacion) {
        Cuenta cuenta = t.getCuenta();
        // El saldo nunca puede quedar negativo (regla de negocio + CHECK en BD): si ya no alcanza o la cuenta
        // se desactivó mientras estaba pendiente, la compra se rechaza sin cargo.
        if (!cuenta.estaActiva() || cuenta.getSaldo().compareTo(t.getTotalCargado()) < 0) {
            t.setEstado(EstadoTransaccion.RECHAZADA);
            t.setCodigoRespuesta("02");
            t.setMensajeRespuesta(cuenta.estaActiva() ? "Saldo insuficiente al confirmar la operación" : "La cuenta se desactivó antes de confirmar la operación");
            return;
        }
        t.setEstado(EstadoTransaccion.EXITOSA);
        t.setCodigoRespuesta(codigo);
        t.setMensajeRespuesta(texto);
        t.setIdTxGestopago(idTx);
        t.setNumeroAutorizacion(autorizacion);
        cuenta.setSaldo(cuenta.getSaldo().subtract(t.getTotalCargado()));
    }
}
