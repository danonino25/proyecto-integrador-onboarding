package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Credenciales compartidas por la Web y la App móvil. */
@Getter
@Setter
public class LoginRequest {

    @NotBlank(message = "El usuario (correo electrónico) es obligatorio")
    @Size(max = 100, message = "El usuario no puede exceder 100 caracteres")
    private String usuario;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(max = 64, message = "La contraseña no puede exceder 64 caracteres")
    private String password;

    @NotBlank(message = "La plataforma es obligatoria")
    @Pattern(regexp = "^(WEB|MOVIL)$", message = "La plataforma debe ser WEB o MOVIL")
    private String plataforma;

    /**
     * Si es true, el usuario confirma que desea cerrar la sesión activa en el otro dispositivo.
     * El cierre real ocurre hasta que el 2FA se valida correctamente.
     */
    private Boolean forzarCierre;
}
