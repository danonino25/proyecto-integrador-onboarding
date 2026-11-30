package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Renglón (y detalle) del historial de compras. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransaccionResponse {
    private Long idTransaccion;
    private LocalDateTime fechaHora;
    private String horaLocal;
    private String producto;
    private String categoria;
    private BigDecimal importe;
    private BigDecimal comision;
    private BigDecimal totalCargado;
    private String referencia;
    private String telefono;
    private String upc;
    private String idTxGestopago;
    private String numeroAutorizacion;
    private String codigoCanje;
    private String instrucciones;
    private String estado;
    private String plataforma;
    private String procesador;
}
