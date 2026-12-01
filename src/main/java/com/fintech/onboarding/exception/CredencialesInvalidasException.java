package com.fintech.onboarding.exception;

/** Correo o contraseña incorrectos (HTTP 401, codigo 10). */
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException(String mensaje) { super(mensaje); }
}
