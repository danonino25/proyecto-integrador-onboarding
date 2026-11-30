package com.fintech.onboarding.exception;

/** Token ausente, inválido, expirado o sesión cerrada (HTTP 401). */
public class NoAutorizadoException extends RuntimeException {
    public NoAutorizadoException(String mensaje) {
        super(mensaje);
    }
}
