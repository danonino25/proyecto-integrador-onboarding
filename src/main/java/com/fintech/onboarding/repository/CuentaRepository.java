package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Cuenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CuentaRepository extends JpaRepository<Cuenta, Long> {
    Optional<Cuenta> findByNumeroCuenta(String numeroCuenta);
    List<Cuenta> findByUsuarioIdOrderByIdAsc(Long usuarioId);
    boolean existsByNumeroCuenta(String numeroCuenta);
}
