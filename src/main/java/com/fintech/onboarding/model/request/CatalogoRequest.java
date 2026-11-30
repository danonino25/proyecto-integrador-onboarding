package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Filtros opcionales del catálogo (se envían en el cuerpo, nunca en la URL). */
@Getter
@Setter
public class CatalogoRequest {

    @Size(max = 60, message = "La categoría no puede exceder 60 caracteres")
    private String categoria;

    @Size(max = 60, message = "El texto de búsqueda no puede exceder 60 caracteres")
    private String busqueda;
}
