package com.fintech.onboarding.model.request;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** La fecha debe corresponder a una persona de al menos {minimo} años y no más de {maximo}. */
@Documented
@Constraint(validatedBy = MayorDeEdadValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface MayorDeEdad {
    String message() default "El cliente debe ser mayor de edad (18 años o más) y la fecha no puede ser mayor a 120 años atrás";
    int minimo() default 18;
    int maximo() default 120;
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
