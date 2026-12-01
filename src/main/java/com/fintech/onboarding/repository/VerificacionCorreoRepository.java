package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.VerificacionCorreo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface VerificacionCorreoRepository extends JpaRepository<VerificacionCorreo, Long> {
    Optional<VerificacionCorreo> findByIdVerificacion(String idVerificacion);
    List<VerificacionCorreo> findByCorreoIgnoreCaseAndUsadoFalse(String correo);
    long countByCorreoIgnoreCaseAndFechaCreacionAfter(String correo, LocalDateTime desde);
    Optional<VerificacionCorreo> findFirstByCorreoIgnoreCaseOrderByFechaCreacionDesc(String correo);
}
