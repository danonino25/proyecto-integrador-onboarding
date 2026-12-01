package com.fintech.onboarding.service;

import com.fintech.onboarding.model.entity.Cliente;
import com.fintech.onboarding.model.entity.Cuenta;
import com.fintech.onboarding.model.entity.Domicilio;
import com.fintech.onboarding.model.entity.Usuario;
import com.fintech.onboarding.model.response.ClienteResponse;
import com.fintech.onboarding.model.response.ClienteResumenResponse;
import com.fintech.onboarding.model.response.CuentaDetalleResponse;

import java.time.LocalDate;
import java.time.Period;

/** Entidad → DTO. Nunca expone contraseña ni PIN. */
final class ClienteMapper {

    private ClienteMapper() {}

    static CuentaDetalleResponse cuenta(Cuenta c) {
        Cliente cl = c.getCliente();
        return new CuentaDetalleResponse(c.getId(), c.getNumeroCuenta(), c.getSaldo(), c.getMoneda(), c.getEstatus().name(),
                c.getFechaApertura(), cl.getId(), cl.getNombreCompleto(), Boolean.TRUE.equals(cl.getActivo()));
    }

    static ClienteResumenResponse resumen(Cliente c) {
        String cuenta = c.getCuentas().isEmpty() ? null : c.getCuentas().get(0).getNumeroCuenta();
        return new ClienteResumenResponse(c.getId(), c.getNombreCompleto(), c.getCurp(), c.getRfc(), c.getCorreo(),
                c.getTelefonoMovil(), cuenta, Boolean.TRUE.equals(c.getActivo()), c.getFechaRegistro());
    }

    static ClienteResponse completo(Cliente c, Usuario u, String rangoDescripcion) {
        Domicilio d = c.getDomicilio();
        ClienteResponse.Domicilio dom = d == null ? null : new ClienteResponse.Domicilio(d.getCalle(), d.getNumeroExterior(),
                d.getNumeroInterior(), d.getColonia(), d.getMunicipio(), d.getEstado(), d.getCodigoPostal(), d.getPais());
        ClienteResponse.Usuario usr = u == null ? null : new ClienteResponse.Usuario(u.getId(), u.getCorreo(),
                Boolean.TRUE.equals(u.getActivo()), u.getUltimoAcceso());
        return new ClienteResponse(c.getId(), c.getVersion(), c.getNombre(), c.getSegundoNombre(), c.getApellidoPaterno(),
                c.getApellidoMaterno(), c.getNombreCompleto(), c.getFechaNacimiento(),
                Period.between(c.getFechaNacimiento(), LocalDate.now()).getYears(), c.getCurp(), c.getRfc(),
                c.getSexo().name(), c.getSexo().getDescripcion(), c.getNacionalidad(), c.getEntidadNacimiento(),
                c.getEstadoCivil().name(), c.getEstadoCivil().getDescripcion(), c.getCorreo(), c.getTelefonoMovil(),
                c.getTelefonoAlterno(), dom, c.getSectorLaboral(),
                CatalogoLaboral.sector(c.getSectorLaboral()).map(CatalogoLaboral.Sector::nombre).orElse(null), c.getOcupacion(), c.getEmpresa(), c.getIngresoMensual(), c.getRangoIngreso(),
                rangoDescripcion, Boolean.TRUE.equals(c.getActivo()), c.getFechaRegistro(), c.getFechaActualizacion(),
                c.getFechaBaja(), c.getMotivoBaja(), c.getCuentas().stream().map(ClienteMapper::cuenta).toList(), usr,
                new ClienteResponse.Consentimiento(c.getVersionTerminos(), c.getFechaAceptaTerminos(),
                        c.getVersionPrivacidad(), c.getFechaAceptaPrivacidad()));
    }
}
