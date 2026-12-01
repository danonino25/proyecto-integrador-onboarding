package com.fintech.onboarding.exception;

public class CurpDuplicadaException extends ClienteYaRegistradoException {
    public CurpDuplicadaException() { super("curp", "Ya existe un cliente registrado con esa CURP"); }
}
