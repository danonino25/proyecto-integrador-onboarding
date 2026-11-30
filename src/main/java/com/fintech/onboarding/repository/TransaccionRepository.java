package com.fintech.onboarding.repository;

import com.fintech.onboarding.model.entity.Transaccion;
import com.fintech.onboarding.model.enums.EstadoTransaccion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransaccionRepository extends JpaRepository<Transaccion, Long> {
    Page<Transaccion> findByUsuarioIdAndEstadoOrderByFechaHoraDesc(Long usuarioId, EstadoTransaccion estado, Pageable pageable);

    /** Pendientes listas para confirmTx: enviadas hace más de 62 s y hace menos de 24 h. */
    List<Transaccion> findByEstadoAndFechaHoraBetween(EstadoTransaccion estado, LocalDateTime desde, LocalDateTime hasta);
}
