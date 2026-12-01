package com.fintech.onboarding.model.entity;

import com.fintech.onboarding.model.enums.Rol;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Usuario de acceso. Cliente (1) — (1) Usuario: se crea automáticamente al registrar al cliente.
 * El correo es el nombre de usuario; la contraseña se guarda cifrada con BCrypt.
 * Los usuarios EJECUTIVO no están ligados a un cliente.
 */
@Getter
@Setter
@Entity
@Table(name = "usuarios",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_usuarios_correo", columnNames = "correo"),
                @UniqueConstraint(name = "uq_usuarios_cliente", columnNames = "cliente_id")
        },
        indexes = @Index(name = "idx_usuarios_activo", columnList = "activo"))
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", foreignKey = @ForeignKey(name = "fk_usuarios_cliente"))
    private Cliente cliente;

    @Column(nullable = false, length = 100)
    private String correo;

    /** Hash BCrypt (nunca se expone en respuestas). */
    @Column(nullable = false, length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Rol rol;

    @Column(nullable = false)
    private Boolean activo;

    /** Protección contra fuerza bruta: intentos fallidos consecutivos y bloqueo temporal. */
    @Column(name = "intentos_fallidos", nullable = false)
    private Integer intentosFallidos = 0;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Column(name = "ultimo_acceso")
    private LocalDateTime ultimoAcceso;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        if (fechaCreacion == null) fechaCreacion = ahora;
        fechaActualizacion = ahora;
        if (activo == null) activo = true;
        if (rol == null) rol = Rol.CLIENTE;
    }

    @PreUpdate
    void alActualizar() {
        fechaActualizacion = LocalDateTime.now();
    }

    /** Nombre para mostrar en la sesión. */
    public String getNombreMostrar() {
        return cliente != null ? cliente.getNombreCompleto() : "Ejecutivo PagoFácil";
    }
}
