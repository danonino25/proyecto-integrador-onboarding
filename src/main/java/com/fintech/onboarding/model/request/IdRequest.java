package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Identificador en el cuerpo (equivale a /{id} en la URL, que la regla del proyecto no permite). */
@Getter
@Setter
public class IdRequest {
    @NotNull(message = "El ID es obligatorio")
    @Positive(message = "El ID debe ser un número positivo")
    private Long id;

    /** Solo para la baja lógica. */
    @Size(max = 200, message = "El motivo admite máximo 200 caracteres")
    private String motivo;
}
