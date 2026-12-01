package com.fintech.onboarding.exception;

public class CorreoDuplicadoException extends ClienteYaRegistradoException {
    public CorreoDuplicadoException() { super("correo", "Ese correo electrónico ya está registrado"); }
}
