package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long>, JpaSpecificationExecutor<Cliente> {

    /** Buscar cliente por CURP. */
    Optional<Cliente> findByCurp(String curp);

    /** Buscar cliente por RFC. */
    Optional<Cliente> findByRfc(String rfc);

    /** Buscar cliente por correo (sin distinguir mayúsculas). */
    Optional<Cliente> findByCorreoIgnoreCase(String correo);

    /** Consultar cliente por número de cuenta. */
    @Query("select c.cliente from Cuenta c where c.numeroCuenta = :numeroCuenta")
    Optional<Cliente> buscarPorNumeroCuenta(String numeroCuenta);

    /** Consultar clientes activos. */
    Page<Cliente> findByActivoTrueOrderByIdAsc(Pageable pageable);

    /** Clientes registrados en un rango de fechas. */
    List<Cliente> findByFechaRegistroBetweenOrderByFechaRegistroAsc(LocalDateTime desde, LocalDateTime hasta);

    boolean existsByCurp(String curp);
    boolean existsByRfc(String rfc);
    boolean existsByCorreoIgnoreCase(String correo);
    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);
}
