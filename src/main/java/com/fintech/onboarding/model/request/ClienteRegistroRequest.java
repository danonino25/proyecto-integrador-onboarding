package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/** Registro de cliente: datos + identificadores oficiales + credenciales de acceso. */
@Getter
@Setter
public class ClienteRegistroRequest extends DatosClienteRequest {

    @NotBlank(message = "La CURP es obligatoria")
    @Pattern(regexp = Reglas.CURP, message = "La CURP debe tener 18 caracteres con el formato oficial (ej. PELJ900515HGTRPN07)")
    private String curp;

    @NotBlank(message = "El RFC es obligatorio")
    @Pattern(regexp = Reglas.RFC, message = "El RFC debe tener 12 o 13 caracteres con el formato oficial (ej. PELJ900515AB1)")
    private String rfc;

    @NotBlank(message = "La contraseña es obligatoria")
    @Pattern(regexp = Reglas.PASSWORD, message = Reglas.MSG_PASSWORD)
    private String password;

    @NotBlank(message = "Confirma la contraseña")
    private String confirmarPassword;

    @NotBlank(message = "El PIN de la cuenta es obligatorio")
    @Pattern(regexp = Reglas.PIN, message = "El PIN debe tener exactamente 4 dígitos")
    private String pin;

    @AssertTrue(message = "Debes aceptar el aviso de privacidad y los términos del servicio")
    private boolean aceptaTerminos;
}
