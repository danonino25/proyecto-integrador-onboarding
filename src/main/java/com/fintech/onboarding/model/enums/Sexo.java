package com.fintech.onboarding.model.enums;

/** Sexo según la CURP: H (hombre), M (mujer), X (no binario, admitido por RENAPO). */
public enum Sexo {
    H("Hombre"), M("Mujer"), X("No binario");

    private final String descripcion;
    Sexo(String descripcion) { this.descripcion = descripcion; }
    public String getDescripcion() { return descripcion; }
}
