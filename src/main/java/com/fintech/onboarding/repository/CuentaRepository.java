package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Cuenta;
import com.fintech.onboarding.model.enums.EstatusCuenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CuentaRepository extends JpaRepository<Cuenta, Long> {
    Optional<Cuenta> findByNumeroCuenta(String numeroCuenta);
    List<Cuenta> findByClienteIdOrderByIdAsc(Long clienteId);
    boolean existsByNumeroCuenta(String numeroCuenta);

    /** Consultar cuentas activas (con su titular para no hacer N+1 consultas). */
    @Query("select c from Cuenta c join fetch c.cliente where c.estatus = :estatus order by c.id")
    List<Cuenta> buscarPorEstatus(EstatusCuenta estatus);

    /** Consultar saldo de una cuenta. */
    @Query("select c.saldo from Cuenta c where c.numeroCuenta = :numeroCuenta")
    Optional<BigDecimal> consultarSaldo(String numeroCuenta);
}
