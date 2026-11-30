package com.fintech.onboarding.exception;

import com.fintech.onboarding.model.response.SesionActivaResponse;

/** Se lanza cuando el usuario ya tiene una sesión abierta en otro dispositivo (HTTP 409). */
public class SesionActivaException extends RuntimeException {

    private final transient SesionActivaResponse datos;

    public SesionActivaException(String mensaje, SesionActivaResponse datos) {
        super(mensaje);
        this.datos = datos;
    }

    public SesionActivaResponse getDatos() {
        return datos;
    }
}
