package com.fintech.onboarding.model.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos modificables del cliente (personales, contacto, domicilio y laborales).
 * Lo comparten el registro y la actualización; CURP, RFC y número de cuenta NO están aquí: no se pueden modificar.
 */
@Getter
@Setter
public class DatosClienteRequest {

    // ---------- Datos personales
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

    @NotNull(message = "La fecha de nacimiento es obligatoria (formato AAAA-MM-DD)")
    @PastOrPresent(message = "La fecha de nacimiento no puede ser una fecha futura")
    @MayorDeEdad
    private LocalDate fechaNacimiento;

    @NotBlank(message = "El sexo es obligatorio")
    @Pattern(regexp = "^(H|M|X)$", message = "El sexo debe ser H (hombre), M (mujer) o X (no binario)")
    private String sexo;

    @NotBlank(message = "La nacionalidad es obligatoria")
    @Pattern(regexp = Reglas.PAIS, message = "La nacionalidad debe ser una clave de país del catálogo")
    private String nacionalidad;

    @NotBlank(message = "La entidad de nacimiento es obligatoria")
    @Pattern(regexp = "^[A-Z]{2}$", message = "La entidad de nacimiento debe ser una clave del catálogo de estados")
    private String entidadNacimiento;

    @NotBlank(message = "El estado civil es obligatorio")
    @Pattern(regexp = "^(SOLTERO|CASADO|UNION_LIBRE|DIVORCIADO|SEPARADO|VIUDO)$", message = "El estado civil debe ser un valor del catálogo")
    private String estadoCivil;

    // ---------- Contacto
    @NotBlank(message = "El correo electrónico es obligatorio")
    @Size(max = 100, message = "El correo admite máximo 100 caracteres")
    @Email(regexp = "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$", message = "El correo no tiene un formato válido (ejemplo: nombre@dominio.com)")
    private String correo;

    @NotBlank(message = "El teléfono móvil es obligatorio")
    @Pattern(regexp = Reglas.TELEFONO, message = "El teléfono móvil debe contener exactamente 10 dígitos")
    private String telefonoMovil;

    @Pattern(regexp = Reglas.TELEFONO_OPCIONAL, message = "El teléfono alternativo debe contener exactamente 10 dígitos")
    private String telefonoAlterno;

    // ---------- Domicilio
    @NotNull(message = "El domicilio es obligatorio")
    @Valid
    private DomicilioRequest domicilio;

    // ---------- Información laboral
    @NotBlank(message = "Selecciona el sector en el que trabajas")
    @Pattern(regexp = "^[A-Z]{3}$", message = "El sector laboral debe ser un valor del catálogo")
    private String sectorLaboral;

    /** Puesto: debe pertenecer al sector elegido (catálogo de puestos, se valida en el servicio). */
    @NotBlank(message = "Selecciona tu puesto de trabajo")
    @Size(min = 2, max = 100, message = "El puesto debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = Reglas.TEXTO_GENERAL, message = "El puesto contiene caracteres no permitidos")
    private String ocupacion;

    @NotBlank(message = "La empresa es obligatoria")
    @Size(min = 2, max = 100, message = "La empresa debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 .,&'\\-/()]+$", message = "La empresa contiene caracteres no permitidos")
    private String empresa;

    @NotNull(message = "El ingreso mensual es obligatorio")
    @DecimalMin(value = "0.01", message = "El ingreso mensual debe ser mayor a cero")
    @DecimalMax(value = "9999999.99", message = "El ingreso mensual no puede exceder $9,999,999.99")
    @Digits(integer = 7, fraction = 2, message = "El ingreso mensual admite máximo 2 decimales")
    private BigDecimal ingresoMensual;

    @NotBlank(message = "Selecciona el rango de ingreso mensual")
    @Pattern(regexp = "^R[1-7]$", message = "El rango de ingreso debe ser un valor del catálogo")
    private String rangoIngreso;
}
