package com.fintech.onboarding.model.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Detalle completo del cliente (sin contraseña ni PIN). */
public record ClienteResponse(
        Long id,
        Long version,
        String nombre,
        String segundoNombre,
        String apellidoPaterno,
        String apellidoMaterno,
        String nombreCompleto,
        LocalDate fechaNacimiento,
        int edad,
        String curp,
        String rfc,
        String sexo,
        String sexoDescripcion,
        String nacionalidad,
        String entidadNacimiento,
        String estadoCivil,
        String estadoCivilDescripcion,
        String correo,
        String telefonoMovil,
        String telefonoAlterno,
        Domicilio domicilio,
        String sectorLaboral,
        String sectorLaboralDescripcion,
        String ocupacion,
        String empresa,
        BigDecimal ingresoMensual,
        String rangoIngreso,
        String rangoIngresoDescripcion,
        boolean activo,
        LocalDateTime fechaRegistro,
        LocalDateTime fechaActualizacion,
        LocalDateTime fechaBaja,
        String motivoBaja,
        List<CuentaDetalleResponse> cuentas,
        Usuario usuario,
        Consentimiento consentimiento
) {
    /** Versión de los términos y del aviso de privacidad que aceptó el cliente, con su fecha. */
    public record Consentimiento(String versionTerminos, LocalDateTime fechaAceptaTerminos,
                                 String versionPrivacidad, LocalDateTime fechaAceptaPrivacidad) {}

    public record Domicilio(String calle, String numeroExterior, String numeroInterior, String colonia, String municipio,
                            String estado, String codigoPostal, String pais) {}

    public record Usuario(Long id, String correo, boolean activo, LocalDateTime ultimoAcceso) {}
}
