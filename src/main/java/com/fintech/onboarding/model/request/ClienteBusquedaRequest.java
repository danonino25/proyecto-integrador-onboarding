package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** Listado paginado con filtros: activos, rango de fechas de registro y texto libre. */
@Getter
@Setter
public class ClienteBusquedaRequest {

    @Size(max = 100, message = "El texto de búsqueda admite máximo 100 caracteres")
    private String texto;

    /** null = todos, true = solo activos, false = solo dados de baja. */
    private Boolean activo;

    @PastOrPresent(message = "La fecha inicial no puede ser futura")
    private LocalDate fechaDesde;

    private LocalDate fechaHasta;

    @Min(value = 0, message = "La página no puede ser negativa")
    private Integer pagina = 0;

    @Min(value = 1, message = "El tamaño mínimo de página es 1")
    @Max(value = 100, message = "El tamaño máximo de página es 100")
    private Integer tamanoPagina = 10;

    @AssertTrue(message = "La fecha inicial no puede ser posterior a la fecha final")
    public boolean isRangoValido() {
        return fechaDesde == null || fechaHasta == null || !fechaDesde.isAfter(fechaHasta);
    }
}
