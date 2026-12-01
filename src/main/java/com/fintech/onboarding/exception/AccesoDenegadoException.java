package com.fintech.onboarding.exception;

/** El usuario autenticado no tiene permiso para esta operación (HTTP 403, codigo 9). */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) { super(mensaje); }
}
