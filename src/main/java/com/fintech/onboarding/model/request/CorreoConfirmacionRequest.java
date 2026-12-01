package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Confirmación del código enviado al correo. */
@Getter
@Setter
public class CorreoConfirmacionRequest {

    @NotBlank(message = "Falta el identificador de la verificación; solicita un código nuevo")
    @Size(max = 36, message = "El identificador de la verificación no es válido")
    private String idVerificacion;

    @NotBlank(message = "Escribe el código de 6 dígitos")
    @Pattern(regexp = "^\\d{6}$", message = "El código debe tener exactamente 6 dígitos")
    private String codigo;
}
