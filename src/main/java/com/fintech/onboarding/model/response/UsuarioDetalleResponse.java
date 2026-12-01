package com.fintech.onboarding.model.response;

import java.time.LocalDateTime;

/** Usuario de acceso (nunca incluye la contraseña). */
public record UsuarioDetalleResponse(
        Long id,
        Long idCliente,
        String correo,
        String rol,
        boolean activo,
        LocalDateTime ultimoAcceso,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {}
