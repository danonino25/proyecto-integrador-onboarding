package com.fintech.onboarding.model.entity;

import com.fintech.onboarding.model.enums.Plataforma;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Reto de doble factor generado después de validar usuario y contraseña.
 * El código de 6 dígitos se guarda cifrado (BCrypt) y expira en pocos minutos.
 */
@Getter
@Setter
@Entity
@Table(name = "desafios_otp")
public class DesafioOtp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_desafio", nullable = false, unique = true, length = 36)
    private String idDesafio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "codigo_hash", nullable = false, length = 100)
    private String codigoHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Plataforma plataforma;

    /** true si el usuario confirmó cerrar la sesión activa en otro dispositivo. */
    @Column(name = "forzar_cierre", nullable = false)
    private Boolean forzarCierre;

    @Column(nullable = false)
    private Integer intentos;

    @Column(nullable = false)
    private Boolean usado;

    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;
}
