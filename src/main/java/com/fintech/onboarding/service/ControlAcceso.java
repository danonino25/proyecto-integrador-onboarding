package com.fintech.onboarding.service;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.exception.AccesoDenegadoException;
import com.fintech.onboarding.model.enums.Rol;
import org.springframework.stereotype.Component;

/** Reglas de autorización: el EJECUTIVO administra a todos; el CLIENTE solo accede a su propia información. */
@Component
public class ControlAcceso {

    public boolean esEjecutivo(UsuarioAutenticado actor) {
        return actor != null && actor.rol() == Rol.EJECUTIVO;
    }

    public void exigirEjecutivo(UsuarioAutenticado actor) {
        if (!esEjecutivo(actor)) {
            throw new AccesoDenegadoException("Esta operación solo la puede realizar un ejecutivo");
        }
    }

    public void exigirPropioOEjecutivo(UsuarioAutenticado actor, Long idCliente) {
        if (esEjecutivo(actor)) return;
        if (actor == null || actor.idCliente() == null || !actor.idCliente().equals(idCliente)) {
            throw new AccesoDenegadoException("Solo puedes consultar o modificar tu propia información");
        }
    }
}
