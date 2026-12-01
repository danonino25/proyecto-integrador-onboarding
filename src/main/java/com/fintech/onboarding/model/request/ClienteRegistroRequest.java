package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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

    @AssertTrue(message = "Debes leer y aceptar los términos y condiciones")
    private boolean aceptaTerminos;

    @AssertTrue(message = "Debes leer y aceptar el aviso de privacidad")
    private boolean aceptaPrivacidad;

    /** Comprobante de que el correo es real: se obtiene al confirmar el código enviado a esa dirección. */
    @NotBlank(message = "Verifica tu correo electrónico con el código que te enviamos")
    @Size(max = 36, message = "El comprobante de verificación del correo no es válido")
    private String idVerificacionCorreo;
}
