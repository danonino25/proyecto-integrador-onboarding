package com.fintech.onboarding.model.response;

import java.time.LocalDateTime;

/** Renglón del listado de clientes. */
public record ClienteResumenResponse(
        Long id,
        String nombreCompleto,
        String curp,
        String rfc,
        String correo,
        String telefonoMovil,
        String numeroCuenta,
        boolean activo,
        LocalDateTime fechaRegistro
) {}
