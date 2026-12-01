package com.fintech.onboarding.service;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.exception.AccesoDenegadoException;
import com.fintech.onboarding.exception.ContrasenaInvalidaException;
import com.fintech.onboarding.exception.UsuarioInactivoException;
import com.fintech.onboarding.exception.UsuarioNoEncontradoException;
import com.fintech.onboarding.model.entity.Usuario;
import com.fintech.onboarding.model.request.CambiarPasswordRequest;
import com.fintech.onboarding.model.response.UsuarioDetalleResponse;
import com.fintech.onboarding.repository.SesionRepository;
import com.fintech.onboarding.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;
    private final PasswordEncoder passwordEncoder;
    private final ControlAcceso acceso;
    private final NotificacionService notificaciones;

    public UsuarioService(UsuarioRepository usuarioRepository, SesionRepository sesionRepository,
                          PasswordEncoder passwordEncoder, ControlAcceso acceso, NotificacionService notificaciones) {
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
        this.passwordEncoder = passwordEncoder;
        this.acceso = acceso;
        this.notificaciones = notificaciones;
    }

    /** Equivale a GET /usuarios/{id}. */
    @Transactional(readOnly = true)
    public UsuarioDetalleResponse consultar(Long id, UsuarioAutenticado actor) {
        if (!acceso.esEjecutivo(actor) && !actor.idUsuario().equals(id)) {
            throw new UsuarioNoEncontradoException(id);
        }
        return mapear(usuarioRepository.findById(id).orElseThrow(() -> new UsuarioNoEncontradoException(id)));
    }

    /** Equivale a PUT /usuarios/{id}/password. Solo el propio usuario puede cambiar su contraseña. */
    @Transactional
    public UsuarioDetalleResponse cambiarPassword(CambiarPasswordRequest r, UsuarioAutenticado actor) {
        if (!actor.idUsuario().equals(r.getId())) {
            throw new AccesoDenegadoException("Solo puedes cambiar tu propia contraseña");
        }
        Usuario u = usuarioRepository.findById(r.getId()).orElseThrow(() -> new UsuarioNoEncontradoException(r.getId()));
        if (!Boolean.TRUE.equals(u.getActivo())) throw new UsuarioInactivoException("El usuario está inactivo");
        if (!passwordEncoder.matches(r.getPasswordActual(), u.getPassword())) {
            throw new ContrasenaInvalidaException("passwordActual", "La contraseña actual no es correcta");
        }
        if (!r.getPasswordNueva().equals(r.getConfirmarPassword())) {
            throw new ContrasenaInvalidaException("confirmarPassword", "Las contraseñas no coinciden");
        }
        if (passwordEncoder.matches(r.getPasswordNueva(), u.getPassword())) {
            throw new ContrasenaInvalidaException("passwordNueva", "La nueva contraseña debe ser distinta a la actual");
        }
        u.setPassword(passwordEncoder.encode(r.getPasswordNueva()));
        // Por seguridad se cierran las demás sesiones abiertas del usuario.
        LocalDateTime ahora = LocalDateTime.now();
        sesionRepository.findByUsuarioIdAndActivaTrue(u.getId()).stream()
                .filter(s -> !s.getIdSesion().equals(actor.idSesion()))
                .forEach(s -> {
                    s.setActiva(false);
                    s.setFechaCierre(ahora);
                    s.setMotivoCierre("Cambiaste tu contraseña.");
                });
        notificaciones.enviarAvisoCambioPassword(u.getCorreo(), u.getCliente() != null ? u.getCliente().getNombre() : u.getCorreo());
        return mapear(u);
    }

    private static UsuarioDetalleResponse mapear(Usuario u) {
        return new UsuarioDetalleResponse(u.getId(), u.getCliente() != null ? u.getCliente().getId() : null, u.getCorreo(),
                u.getRol().name(), Boolean.TRUE.equals(u.getActivo()), u.getUltimoAcceso(), u.getFechaCreacion(), u.getFechaActualizacion());
    }
}
