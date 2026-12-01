package com.fintech.onboarding.model.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SaldoResponse(String numeroCuenta, BigDecimal saldo, String moneda, String estatus, LocalDateTime consultadoEn) {}
