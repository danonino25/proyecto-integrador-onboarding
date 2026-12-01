package com.fintech.onboarding.model.entity;

import com.fintech.onboarding.model.enums.EstadoCivil;
import com.fintech.onboarding.model.enums.Sexo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente persona física. Relaciones: Cliente (1)—(1) Domicilio, Cliente (1)—(1) Usuario, Cliente (1)—(N) Cuenta.
 * CURP, RFC y correo son únicos (restricción en BD + validación previa en el servicio).
 */
@Getter
@Setter
@Entity
@Table(name = "clientes",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_clientes_curp", columnNames = "curp"),
                @UniqueConstraint(name = "uq_clientes_rfc", columnNames = "rfc"),
                @UniqueConstraint(name = "uq_clientes_correo", columnNames = "correo")
        },
        indexes = {
                @Index(name = "idx_clientes_activo", columnList = "activo"),
                @Index(name = "idx_clientes_fecha_registro", columnList = "fecha_registro"),
                @Index(name = "idx_clientes_apellidos", columnList = "apellido_paterno, apellido_materno")
        })
@Check(name = "ck_clientes_ingreso", constraints = "ingreso_mensual > 0")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Bloqueo optimista: evita que dos ejecutivos sobrescriban cambios simultáneos. */
    @Version
    private Long version;

    // ---------- Datos personales
    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(name = "segundo_nombre", length = 50)
    private String segundoNombre;

    @Column(name = "apellido_paterno", nullable = false, length = 50)
    private String apellidoPaterno;

    @Column(name = "apellido_materno", nullable = false, length = 50)
    private String apellidoMaterno;

    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;

    @Column(nullable = false, length = 18, updatable = false)
    private String curp;

    @Column(nullable = false, length = 13, updatable = false)
    private String rfc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 1)
    private Sexo sexo;

    /** Código ISO 3166-1 alfa-2 (catálogo de países). */
    @Column(nullable = false, length = 2)
    private String nacionalidad;

    /** Clave de entidad federativa de nacimiento (para la CURP); NE = nacido en el extranjero. */
    @Column(name = "entidad_nacimiento", nullable = false, length = 2)
    private String entidadNacimiento;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_civil", nullable = false, length = 15)
    private EstadoCivil estadoCivil;

    // ---------- Contacto
    @Column(nullable = false, length = 100)
    private String correo;

    @Column(name = "telefono_movil", nullable = false, length = 10)
    private String telefonoMovil;

    @Column(name = "telefono_alterno", length = 10)
    private String telefonoAlterno;

    // ---------- Información laboral
    /** Clave del catálogo de sectores (CatalogoLaboral). Nula solo en registros anteriores al catálogo. */
    @Column(name = "sector_laboral", length = 3)
    private String sectorLaboral;

    /** Puesto de trabajo, del catálogo de puestos del sector. */
    @Column(nullable = false, length = 100)
    private String ocupacion;

    @Column(nullable = false, length = 100)
    private String empresa;

    @Column(name = "ingreso_mensual", nullable = false, precision = 14, scale = 2)
    private BigDecimal ingresoMensual;

    /** Clave del catálogo de rangos de ingreso. */
    @Column(name = "rango_ingreso", nullable = false, length = 20)
    private String rangoIngreso;

    // ---------- Control
    @Column(nullable = false)
    private Boolean activo;

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    @Column(name = "motivo_baja", length = 200)
    private String motivoBaja;

    // ---------- Consentimiento (evidencia de qué versión aceptó y cuándo)
    @Column(name = "version_terminos", length = 20, updatable = false)
    private String versionTerminos;

    @Column(name = "fecha_acepta_terminos", updatable = false)
    private LocalDateTime fechaAceptaTerminos;

    @Column(name = "version_privacidad", length = 20, updatable = false)
    private String versionPrivacidad;

    @Column(name = "fecha_acepta_privacidad", updatable = false)
    private LocalDateTime fechaAceptaPrivacidad;

    @OneToOne(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Domicilio domicilio;

    @OneToMany(mappedBy = "cliente", fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<Cuenta> cuentas = new ArrayList<>();

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        if (fechaRegistro == null) fechaRegistro = ahora;
        fechaActualizacion = ahora;
        if (activo == null) activo = true;
    }

    @PreUpdate
    void alActualizar() {
        fechaActualizacion = LocalDateTime.now();
    }

    public String getNombreCompleto() {
        StringBuilder sb = new StringBuilder(nombre);
        if (segundoNombre != null && !segundoNombre.isBlank()) sb.append(' ').append(segundoNombre);
        sb.append(' ').append(apellidoPaterno);
        if (apellidoMaterno != null && !apellidoMaterno.isBlank()) sb.append(' ').append(apellidoMaterno);
        return sb.toString();
    }
}
