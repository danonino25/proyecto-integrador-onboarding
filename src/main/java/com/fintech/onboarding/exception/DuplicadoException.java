package com.fintech.onboarding.exception;

/** Base de los datos únicos repetidos (HTTP 409, codigo 8). Indica el campo para resaltarlo en el formulario. */
public class DuplicadoException extends RuntimeException {
    private final String campo;
    public DuplicadoException(String campo, String mensaje) { super(mensaje); this.campo = campo; }
    public String getCampo() { return campo; }
}
