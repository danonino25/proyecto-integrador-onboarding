package com.fintech.onboarding.exception;

/**
 * No fue posible comunicarse con Gestopago o su respuesta no es utilizable (HTTP 503, codigo 7).
 * Cuando ocurre en sendTx antes de enviar la petición, se garantiza que no se cobró nada.
 */
public class GestopagoNoDisponibleException extends RuntimeException {
    public GestopagoNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public GestopagoNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
