package com.fintech.onboarding.exception;

public class RfcDuplicadoException extends ClienteYaRegistradoException {
    public RfcDuplicadoException() { super("rfc", "Ya existe un cliente registrado con ese RFC"); }
}
