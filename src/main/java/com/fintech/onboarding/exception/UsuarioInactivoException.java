package com.fintech.onboarding.exception;

/** Usuario dado de baja o bloqueado temporalmente (HTTP 403, codigo 11). */
public class UsuarioInactivoException extends RuntimeException {
    public UsuarioInactivoException(String mensaje) { super(mensaje); }
}
