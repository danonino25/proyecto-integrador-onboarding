package com.fintech.onboarding.model.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;
import java.util.stream.Stream;

/** Consulta de UN cliente por ID, CURP, RFC, correo o número de cuenta (exactamente un criterio). */
@Getter
@Setter
public class ClienteConsultaRequest {

    @Positive(message = "El ID debe ser un número positivo")
    private Long id;

    @Pattern(regexp = "^$|" + Reglas.CURP, message = "La CURP debe tener 18 caracteres con el formato oficial")
    private String curp;

    @Pattern(regexp = "^$|" + Reglas.RFC, message = "El RFC debe tener 12 o 13 caracteres con el formato oficial")
    private String rfc;

    @Size(max = 100, message = "El correo admite máximo 100 caracteres")
    private String correo;

    @Pattern(regexp = "^$|" + Reglas.NUMERO_CUENTA, message = "El número de cuenta tiene 10 dígitos")
    private String numeroCuenta;

    @AssertTrue(message = "Indica exactamente un criterio: id, curp, rfc, correo o numeroCuenta")
    public boolean isUnSoloCriterio() {
        return Stream.of(id, vacioANull(curp), vacioANull(rfc), vacioANull(correo), vacioANull(numeroCuenta))
                .filter(Objects::nonNull).count() == 1;
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
