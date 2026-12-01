package com.fintech.onboarding.model.entity;

import com.fintech.onboarding.model.enums.EstatusCuenta;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Cuenta bancaria del cliente (Cliente 1 — N Cuenta). El saldo nunca puede ser negativo. */
@Getter
@Setter
@Entity
@Table(name = "cuentas",
        uniqueConstraints = @UniqueConstraint(name = "uq_cuentas_numero", columnNames = "numero_cuenta"),
        indexes = {
                @Index(name = "idx_cuentas_cliente", columnList = "cliente_id"),
                @Index(name = "idx_cuentas_estatus", columnList = "estatus")
        })
@Check(name = "ck_cuentas_saldo", constraints = "saldo >= 0")
public class Cuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(name = "numero_cuenta", nullable = false, length = 10, updatable = false)
    private String numeroCuenta;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal saldo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstatusCuenta estatus;

    /** PIN de 4 dígitos para autorizar compras desde la Web o la App. */
    @Column(nullable = false, length = 4)
    private String pin;

    @Column(nullable = false, length = 3)
    private String moneda = "MXN";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cuentas_cliente"))
    private Cliente cliente;

    @Column(name = "fecha_apertura", nullable = false, updatable = false)
    private LocalDateTime fechaApertura;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        if (fechaApertura == null) fechaApertura = ahora;
        fechaActualizacion = ahora;
        if (estatus == null) estatus = EstatusCuenta.ACTIVA;
    }

    @PreUpdate
    void alActualizar() {
        fechaActualizacion = LocalDateTime.now();
    }

    public boolean estaActiva() {
        return estatus == EstatusCuenta.ACTIVA;
    }
}
