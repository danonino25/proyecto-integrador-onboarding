package com.fintech.onboarding.exception;

public class CuentaNoEncontradaException extends RecursoNoEncontradoException {
    public CuentaNoEncontradaException(String numeroCuenta) { super("No existe la cuenta " + numeroCuenta); }
}
