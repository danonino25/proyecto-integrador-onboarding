package com.fintech.onboarding.exception;

/** Límite de envíos alcanzado, por ejemplo códigos de verificación (HTTP 429, código 13). */
public class DemasiadasSolicitudesException extends RuntimeException {
    public DemasiadasSolicitudesException(String mensaje) { super(mensaje); }
}
