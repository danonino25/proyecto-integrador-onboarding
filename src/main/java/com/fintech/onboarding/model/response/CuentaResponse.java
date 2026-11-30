package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CuentaResponse {
    private String numeroCuenta;
    private BigDecimal saldo;
    private boolean activa;
}
