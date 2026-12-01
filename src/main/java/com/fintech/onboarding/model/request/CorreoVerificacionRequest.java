package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Solicitud del código de verificación del correo durante el registro. */
@Getter
@Setter
public class CorreoVerificacionRequest {

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Size(max = 100, message = "El correo admite máximo 100 caracteres")
    @Email(regexp = "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$", message = "El correo no tiene un formato válido (ejemplo: nombre@dominio.com)")
    private String correo;

    /** Nombre para el saludo del correo (opcional). */
    @Size(max = 50, message = "El nombre admite máximo 50 caracteres")
    @Pattern(regexp = "^$|" + Reglas.NOMBRE, message = "El nombre admite " + Reglas.MSG_NOMBRE)
    private String nombre;
}
