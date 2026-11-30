package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Confirmación explícita para cerrar la sesión activa en otro dispositivo.
 * Se vuelven a pedir las credenciales para que nadie pueda expulsar una sesión ajena.
 */
@Getter
@Setter
public class ForzarCierreSesionRequest {

    @NotBlank(message = "El usuario (correo electrónico) es obligatorio")
    @Size(max = 100, message = "El usuario no puede exceder 100 caracteres")
    private String usuario;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(max = 64, message = "La contraseña no puede exceder 64 caracteres")
    private String password;

    @NotBlank(message = "La plataforma es obligatoria")
    @Pattern(regexp = "^(WEB|MOVIL)$", message = "La plataforma debe ser WEB o MOVIL")
    private String plataforma;
}
