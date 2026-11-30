package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.DesafioOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DesafioOtpRepository extends JpaRepository<DesafioOtp, Long> {
    Optional<DesafioOtp> findByIdDesafio(String idDesafio);
    List<DesafioOtp> findByUsuarioIdAndUsadoFalse(Long usuarioId);
}
