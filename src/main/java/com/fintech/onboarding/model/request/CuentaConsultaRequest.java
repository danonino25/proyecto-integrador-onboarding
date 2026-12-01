package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CuentaConsultaRequest {
    @NotBlank(message = "El número de cuenta es obligatorio")
    @Pattern(regexp = Reglas.NUMERO_CUENTA, message = "El número de cuenta debe tener exactamente 10 dígitos")
    private String numeroCuenta;
}
