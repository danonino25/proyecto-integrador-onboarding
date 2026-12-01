package com.fintech.onboarding.exception;

import java.util.Map;

/** Error de validación de negocio con detalle por campo (HTTP 400, codigo 1). */
public class ValidacionException extends RuntimeException {
    private final transient Map<String, String> errores;
    public ValidacionException(String campo, String mensaje) { this(Map.of(campo, mensaje)); }
    public ValidacionException(Map<String, String> errores) {
        super("Datos no válidos: " + String.join("; ", errores.values()));
        this.errores = errores;
    }
    public Map<String, String> getErrores() { return errores; }
}
