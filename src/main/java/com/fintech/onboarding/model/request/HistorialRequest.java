package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/** Paginación del historial de compras exitosas. */
@Getter
@Setter
public class HistorialRequest {

    @Min(value = 0, message = "La página no puede ser negativa")
    private Integer pagina = 0;

    @Min(value = 1, message = "El tamaño de página mínimo es 1")
    @Max(value = 50, message = "El tamaño de página máximo es 50")
    private Integer tamanoPagina = 10;
}
