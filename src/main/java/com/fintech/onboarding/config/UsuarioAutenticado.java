package com.fintech.onboarding.config;

import com.fintech.onboarding.exception.NoAutorizadoException;
import com.fintech.onboarding.model.enums.Plataforma;
import com.fintech.onboarding.model.enums.Rol;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Identidad del usuario extraída del JWT y validada contra la tabla de sesiones.
 * Se obtiene desde el contexto de seguridad, nunca desde parámetros de la URL.
 */
public record UsuarioAutenticado(Long idUsuario, String email, String idSesion, Plataforma plataforma, Rol rol, Long idCliente) {

    public static UsuarioAutenticado actual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UsuarioAutenticado usuario)) {
            throw new NoAutorizadoException("Debes iniciar sesión para realizar esta operación");
        }
        return usuario;
    }
}
