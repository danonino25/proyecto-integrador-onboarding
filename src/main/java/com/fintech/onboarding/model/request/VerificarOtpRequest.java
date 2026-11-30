package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerificarOtpRequest {

    @NotBlank(message = "El identificador del desafío 2FA es obligatorio")
    @Size(max = 36, message = "El identificador del desafío no es válido")
    private String idDesafio;

    @NotBlank(message = "El código de verificación es obligatorio")
    @Pattern(regexp = "^\\d{6}$", message = "El código de verificación debe tener 6 dígitos")
    private String codigo;
}
