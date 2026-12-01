package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** Datos mínimos para sugerir CURP y RFC. */
@Getter
@Setter
public class CurpCalculoRequest {
    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 50, message = "El nombre debe tener entre 2 y 50 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "El nombre admite " + Reglas.MSG_NOMBRE)
    private String nombre;

    @Size(max = 50, message = "El segundo nombre admite máximo 50 caracteres")
    @Pattern(regexp = "^$|" + Reglas.NOMBRE, message = "El segundo nombre admite " + Reglas.MSG_NOMBRE)
    private String segundoNombre;

    @NotBlank(message = "El apellido paterno es obligatorio")
    @Size(min = 2, max = 50, message = "El apellido paterno debe tener entre 2 y 50 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "El apellido paterno admite " + Reglas.MSG_NOMBRE)
    private String apellidoPaterno;

    @NotBlank(message = "El apellido materno es obligatorio")
    @Size(min = 2, max = 50, message = "El apellido materno debe tener entre 2 y 50 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "El apellido materno admite " + Reglas.MSG_NOMBRE)
    private String apellidoMaterno;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @PastOrPresent(message = "La fecha de nacimiento no puede ser futura")
    private LocalDate fechaNacimiento;

    @NotBlank(message = "El sexo es obligatorio")
    @Pattern(regexp = "^(H|M|X)$", message = "El sexo debe ser H, M o X")
    private String sexo;

    @NotBlank(message = "La entidad de nacimiento es obligatoria")
    @Pattern(regexp = "^[A-Z]{2}$", message = "La entidad de nacimiento debe ser una clave del catálogo")
    private String entidadNacimiento;
}
