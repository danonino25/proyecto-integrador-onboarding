package com.fintech.onboarding.exception;

/** El cliente ya existe (misma CURP, RFC o correo de un registro previo). */
public class ClienteYaRegistradoException extends DuplicadoException {
    public ClienteYaRegistradoException(String campo, String mensaje) { super(campo, mensaje); }
}
