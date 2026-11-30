package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Respuesta final tras validar el 2FA: token de sesión + perfil. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String tipoToken;
    /** Número de sesiones de otros dispositivos que se cerraron para emitir este token. */
    private int sesionesCerradas;
    private PerfilSesionResponse perfil;
}
