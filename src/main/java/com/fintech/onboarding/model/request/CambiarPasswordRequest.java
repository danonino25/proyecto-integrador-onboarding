package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CambiarPasswordRequest {
    @NotNull(message = "El ID del usuario es obligatorio")
    @Positive(message = "El ID del usuario debe ser positivo")
    private Long id;

    @NotBlank(message = "Escribe tu contraseña actual")
    @Size(max = 64, message = "La contraseña admite máximo 64 caracteres")
    private String passwordActual;

    @NotBlank(message = "Escribe la nueva contraseña")
    @Pattern(regexp = Reglas.PASSWORD, message = Reglas.MSG_PASSWORD)
    private String passwordNueva;

    @NotBlank(message = "Confirma la nueva contraseña")
    private String confirmarPassword;
}
