package com.fintech.onboarding.model.enums;

public enum EstadoCivil {
    SOLTERO("Soltero(a)"), CASADO("Casado(a)"), UNION_LIBRE("Unión libre"),
    DIVORCIADO("Divorciado(a)"), SEPARADO("Separado(a)"), VIUDO("Viudo(a)");

    private final String descripcion;
    EstadoCivil(String descripcion) { this.descripcion = descripcion; }
    public String getDescripcion() { return descripcion; }
}
