package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreoIgnoreCase(String correo);
    Optional<Usuario> findByClienteId(Long clienteId);
    boolean existsByCorreoIgnoreCase(String correo);
}
