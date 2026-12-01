package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Domicilio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DomicilioRepository extends JpaRepository<Domicilio, Long> {
    Optional<Domicilio> findByClienteId(Long clienteId);
}
