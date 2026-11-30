package com.fintech.onboarding.model.entity;

import com.fintech.onboarding.model.enums.Plataforma;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Sesión emitida tras validar credenciales + 2FA.
 * Regla de sesión única: un usuario solo puede tener UNA sesión vigente (activa = true).
 */
@Getter
@Setter
@Entity
@Table(name = "sesiones")
public class Sesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /** Identificador público de la sesión (claim "sid" del JWT). */
    @Column(name = "id_sesion", nullable = false, unique = true, length = 36)
    private String idSesion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Plataforma plataforma;

    @Column(nullable = false)
    private Boolean activa;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    @Column(name = "motivo_cierre", length = 150)
    private String motivoCierre;

    public boolean estaVigente() {
        return Boolean.TRUE.equals(activa) && fechaExpiracion.isAfter(LocalDateTime.now());
    }
}
