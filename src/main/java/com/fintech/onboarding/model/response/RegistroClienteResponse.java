package com.fintech.onboarding.model.response;

/** Resultado del registro: cliente + cuenta creada automáticamente + usuario de acceso. */
public record RegistroClienteResponse(
        Long idCliente,
        String nombreCompleto,
        String correo,
        CuentaDetalleResponse cuenta,
        Long idUsuario,
        boolean correoBienvenidaEnviado
) {}
