package com.fintech.onboarding.config;

import com.fintech.onboarding.model.entity.Sesion;
import com.fintech.onboarding.repository.SesionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Lee el header Authorization: Bearer <jwt>, valida la firma y además verifica
 * que la sesión siga activa en BD. Así, cuando se fuerza el cierre desde otro
 * dispositivo, el token anterior deja de funcionar de inmediato aunque no haya expirado.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String ATRIBUTO_ERROR = "auth.error";

    private final JwtService jwtService;
    private final SesionRepository sesionRepository;

    public JwtAuthFilter(JwtService jwtService, SesionRepository sesionRepository) {
        this.jwtService = jwtService;
        this.sesionRepository = sesionRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        Optional<UsuarioAutenticado> identidad = jwtService.leerToken(header.substring(7).trim());
        if (identidad.isEmpty()) {
            request.setAttribute(ATRIBUTO_ERROR, "Tu sesión expiró o el token no es válido. Inicia sesión de nuevo.");
            chain.doFilter(request, response);
            return;
        }

        UsuarioAutenticado usuario = identidad.get();
        Optional<Sesion> sesion = sesionRepository.findByIdSesion(usuario.idSesion());
        if (sesion.isEmpty() || !sesion.get().estaVigente()) {
            String motivo = sesion.map(Sesion::getMotivoCierre).orElse(null);
            request.setAttribute(ATRIBUTO_ERROR, motivo != null
                    ? "Tu sesión fue cerrada. " + motivo
                    : "Tu sesión ya no está activa. Inicia sesión de nuevo.");
            chain.doFilter(request, response);
            return;
        }

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(usuario, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
        chain.doFilter(request, response);
    }
}
