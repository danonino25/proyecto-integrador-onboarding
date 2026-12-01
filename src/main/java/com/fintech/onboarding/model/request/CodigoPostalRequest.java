package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CodigoPostalRequest {
    @NotBlank(message = "El código postal es obligatorio")
    @Pattern(regexp = Reglas.CODIGO_POSTAL, message = "El código postal debe tener exactamente 5 dígitos")
    private String codigoPostal;
}
