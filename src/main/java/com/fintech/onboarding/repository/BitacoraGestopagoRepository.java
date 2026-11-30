package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.BitacoraGestopago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BitacoraGestopagoRepository extends JpaRepository<BitacoraGestopago, Long> {
}
