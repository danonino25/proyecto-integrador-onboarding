package com.fintech.onboarding.exception;

public class UsuarioNoEncontradoException extends RecursoNoEncontradoException {
    public UsuarioNoEncontradoException(Long id) { super("No existe el usuario con ID " + id); }
}
