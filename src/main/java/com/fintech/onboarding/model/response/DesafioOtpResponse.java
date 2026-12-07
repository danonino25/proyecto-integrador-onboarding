package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Respuesta del login: credenciales correctas, falta validar el segundo factor. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DesafioOtpResponse {
    private boolean requiere2fa;
    private String idDesafio;
    private String destino;
    private long expiraEnSegundos;
    private int intentosPermitidos;
    /** true si al verificar el OTP se cerrará la sesión abierta en el otro dispositivo. */
    private boolean cerraraSesionPrevia;
    /** Solo para pruebas en vivo (app.otp.mostrar-en-respuesta=true). */
    private String otpDemo;
    /** true si el código se envió por correo electrónico. */
    private boolean enviadoPorCorreo;
    /**
     * Sesión ya abierta cuando no se exige segundo factor (requiere2fa=false): el correo se comprobó con un código
     * al registrarse, así que el inicio de sesión no vuelve a pedir uno.
     */
    private LoginResponse sesion;
}
