package com.fintech.onboarding.exception;

/** El proveedor de correo no aceptó el mensaje (HTTP 503, código 12). */
public class CorreoNoEnviadoException extends RuntimeException {
    public CorreoNoEnviadoException(String mensaje) { super(mensaje); }
}
