package com.fintech.onboarding.exception;

/**
 * La petición sendTx sí se envió, pero Gestopago no respondió a tiempo. El resultado es incierto:
 * la transacción queda PENDIENTE y se resuelve con confirmTx después de 62 segundos.
 */
public class GestopagoSinRespuestaException extends RuntimeException {
    public GestopagoSinRespuestaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
