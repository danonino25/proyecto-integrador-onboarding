package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.NegocioException;
import com.fintech.onboarding.exception.RecursoNoEncontradoException;
import com.fintech.onboarding.model.entity.Cuenta;
import com.fintech.onboarding.model.entity.Usuario;
import com.fintech.onboarding.model.request.UsuarioBusquedaRequest;
import com.fintech.onboarding.model.request.UsuarioCrearRequest;
import com.fintech.onboarding.model.response.UsuarioResponse;
import com.fintech.onboarding.repository.CuentaRepository;
import com.fintech.onboarding.repository.UsuarioRepository;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UsuarioService {

    private static final BigDecimal SALDO_INICIAL_DEMO = new BigDecimal("1000.00");

    private final UsuarioRepository usuarioRepository;
    private final CuentaRepository cuentaRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public UsuarioService(UsuarioRepository usuarioRepository, CuentaRepository cuentaRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.cuentaRepository = cuentaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UsuarioResponse registrarUsuario(UsuarioCrearRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail().trim().toLowerCase())) {
            throw new NegocioException("El correo electrónico ya se encuentra registrado");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(request.getNombre());
        usuario.setEmail(request.getEmail().trim().toLowerCase());
        usuario.setTelefono(request.getTelefono());
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));

        Usuario usuarioGuardado = usuarioRepository.save(usuario);

        // Cada usuario nuevo recibe una cuenta activa con saldo de prueba para operar en el sandbox
        Cuenta cuenta = new Cuenta();
        cuenta.setNumeroCuenta(generarNumeroCuenta());
        cuenta.setSaldo(SALDO_INICIAL_DEMO);
        cuenta.setActiva(true);
        cuenta.setPin(request.getPin());
        cuenta.setUsuario(usuarioGuardado);
        cuentaRepository.save(cuenta);
        return mapToResponse(usuarioGuardado);
    }

    public List<UsuarioResponse> buscarUsuarios(UsuarioBusquedaRequest request) {
        Usuario usuarioFiltro = new Usuario();
        
        if (request.getId() != null) usuarioFiltro.setId(request.getId());
        if (request.getNombre() != null && !request.getNombre().isBlank()) usuarioFiltro.setNombre(request.getNombre());
        if (request.getEmail() != null && !request.getEmail().isBlank()) usuarioFiltro.setEmail(request.getEmail());
        if (request.getEstatus() != null && !request.getEstatus().isBlank()) usuarioFiltro.setEstatus(request.getEstatus());

        ExampleMatcher matcher = ExampleMatcher.matching()
                .withIgnoreCase()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING);

        Example<Usuario> example = Example.of(usuarioFiltro, matcher);
        List<Usuario> resultados = usuarioRepository.findAll(example);

        if (resultados.isEmpty()) {
            throw new RecursoNoEncontradoException("No se encontraron usuarios con los criterios de búsqueda especificados");
        }

        return resultados.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private String generarNumeroCuenta() {
        String numero;
        do {
            numero = String.format("%010d", (long) (random.nextDouble() * 10_000_000_000L));
        } while (cuentaRepository.existsByNumeroCuenta(numero));
        return numero;
    }

    private UsuarioResponse mapToResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getTelefono(),
                usuario.getEstatus(),
                usuario.getFechaCreacion()
        );
    }
}