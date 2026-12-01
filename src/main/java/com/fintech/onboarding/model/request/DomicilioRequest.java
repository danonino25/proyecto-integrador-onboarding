package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DomicilioRequest {

    @NotBlank(message = "La calle es obligatoria")
    @Size(min = 2, max = 100, message = "La calle debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = Reglas.TEXTO_GENERAL, message = "La calle contiene caracteres no permitidos")
    private String calle;

    @NotBlank(message = "El número exterior es obligatorio")
    @Pattern(regexp = Reglas.NUMERO_DOMICILIO, message = "El número exterior admite de 1 a 10 letras, números, guion o diagonal")
    private String numeroExterior;

    @Pattern(regexp = Reglas.NUMERO_DOMICILIO_OPCIONAL, message = "El número interior admite de 1 a 10 letras, números, guion o diagonal")
    private String numeroInterior;

    @NotBlank(message = "La colonia es obligatoria")
    @Size(min = 2, max = 100, message = "La colonia debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = Reglas.TEXTO_GENERAL, message = "La colonia contiene caracteres no permitidos")
    private String colonia;

    @NotBlank(message = "El municipio o alcaldía es obligatorio")
    @Size(min = 2, max = 100, message = "El municipio debe tener entre 2 y 100 caracteres")
    @Pattern(regexp = Reglas.TEXTO_GENERAL, message = "El municipio contiene caracteres no permitidos")
    private String municipio;

    @NotBlank(message = "El estado es obligatorio")
    @Size(min = 2, max = 60, message = "El estado debe tener entre 2 y 60 caracteres")
    private String estado;

    @NotBlank(message = "El código postal es obligatorio")
    @Pattern(regexp = Reglas.CODIGO_POSTAL, message = "El código postal debe tener exactamente 5 dígitos")
    private String codigoPostal;

    @NotBlank(message = "El país es obligatorio")
    @Pattern(regexp = Reglas.PAIS, message = "El país debe ser una clave ISO de 2 letras del catálogo")
    private String pais;
}
