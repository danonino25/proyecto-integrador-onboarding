package com.fintech.onboarding.model.request;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.Period;

public class MayorDeEdadValidator implements ConstraintValidator<MayorDeEdad, LocalDate> {

    private int minimo;
    private int maximo;

    @Override
    public void initialize(MayorDeEdad anotacion) {
        this.minimo = anotacion.minimo();
        this.maximo = anotacion.maximo();
    }

    @Override
    public boolean isValid(LocalDate fecha, ConstraintValidatorContext ctx) {
        if (fecha == null || fecha.isAfter(LocalDate.now())) return true; // lo reportan @NotNull y @PastOrPresent
        int edad = Period.between(fecha, LocalDate.now()).getYears();
        return edad >= minimo && edad <= maximo;
    }
}
