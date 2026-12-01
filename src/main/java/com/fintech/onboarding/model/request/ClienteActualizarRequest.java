package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** Actualización: solo datos personales, contacto, domicilio y laborales (CURP, RFC y cuenta son inmutables). */
@Getter
@Setter
public class ClienteActualizarRequest extends DatosClienteRequest {

    @NotNull(message = "El ID del cliente es obligatorio")
    @Positive(message = "El ID del cliente debe ser positivo")
    private Long id;

    /** Versión leída por el cliente (bloqueo optimista). Opcional. */
    private Long version;
}
