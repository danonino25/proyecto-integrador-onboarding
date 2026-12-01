package com.fintech.onboarding.model.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Cuenta bancaria con su titular (sin PIN). */
public record CuentaDetalleResponse(
        Long id,
        String numeroCuenta,
        BigDecimal saldo,
        String moneda,
        String estatus,
        LocalDateTime fechaApertura,
        Long idCliente,
        String titular,
        boolean clienteActivo
) {}
