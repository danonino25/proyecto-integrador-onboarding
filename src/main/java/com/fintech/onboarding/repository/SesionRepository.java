package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SesionRepository extends JpaRepository<Sesion, Long> {
    Optional<Sesion> findByIdSesion(String idSesion);
    List<Sesion> findByUsuarioIdAndActivaTrue(Long usuarioId);
}
