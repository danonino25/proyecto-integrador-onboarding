package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Resultado de sendTx. estadoTransaccion: EXITOSA, RECHAZADA, PENDIENTE o ERROR_COMUNICACION. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagoServicioResponse {
    private Long idTransaccion;
    private String numeroCuenta;
    private String upc;
    private String horaLocal;
    private BigDecimal montoPago;
    private BigDecimal comision;
    /** Lo que realmente se descontó de la cuenta (0 si no fue exitosa). */
    private BigDecimal totalCargado;
    private BigDecimal saldoRestante;
    private String estadoTransaccion;
    private String producto;
    private String referencia;
    /** ID_TX que asigna Gestopago. */
    private String idTxGestopago;
    private String numeroAutorizacion;
    /** PIN de canje para tarjetas de regalo. */
    private String codigoCanje;
    private String instrucciones;
    private String codigoRespuesta;
    private String mensajeProveedor;
    /** INTERNO (motor de pagos propio) o GESTOPAGO. */
    private String procesador;
}
