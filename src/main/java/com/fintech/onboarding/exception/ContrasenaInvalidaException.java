package com.fintech.onboarding.exception;

/** La contraseña no cumple la política o la actual no coincide. */
public class ContrasenaInvalidaException extends ValidacionException {
    public ContrasenaInvalidaException(String campo, String mensaje) { super(campo, mensaje); }
}
