package com.fintech.onboarding.exception;

public class ClienteNoEncontradoException extends RecursoNoEncontradoException {
    public ClienteNoEncontradoException(String criterio) { super("No se encontró ningún cliente con " + criterio); }
}
