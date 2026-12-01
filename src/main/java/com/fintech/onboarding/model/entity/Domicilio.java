package com.fintech.onboarding.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Domicilio del cliente: relación 1 a 1 estricta (cliente_id único). */
@Getter
@Setter
@Entity
@Table(name = "domicilios",
        uniqueConstraints = @UniqueConstraint(name = "uq_domicilios_cliente", columnNames = "cliente_id"),
        indexes = @Index(name = "idx_domicilios_codigo_postal", columnList = "codigo_postal"))
public class Domicilio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false, foreignKey = @ForeignKey(name = "fk_domicilios_cliente"))
    private Cliente cliente;

    @Column(nullable = false, length = 100)
    private String calle;

    @Column(name = "numero_exterior", nullable = false, length = 10)
    private String numeroExterior;

    @Column(name = "numero_interior", length = 10)
    private String numeroInterior;

    @Column(nullable = false, length = 100)
    private String colonia;

    @Column(nullable = false, length = 100)
    private String municipio;

    @Column(nullable = false, length = 60)
    private String estado;

    @Column(name = "codigo_postal", nullable = false, length = 5)
    private String codigoPostal;

    /** Código ISO 3166-1 alfa-2. */
    @Column(nullable = false, length = 2)
    private String pais;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    @PreUpdate
    void sellar() {
        fechaActualizacion = LocalDateTime.now();
    }
}
