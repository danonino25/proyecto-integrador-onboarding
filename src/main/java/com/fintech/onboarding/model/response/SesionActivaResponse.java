package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Datos devueltos (HTTP 409) cuando el usuario ya tiene una sesión abierta en otro dispositivo. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SesionActivaResponse {
    private boolean sesionActiva;
    private String plataformaActiva;
    private LocalDateTime fechaInicio;
    private String accionRequerida;
}
