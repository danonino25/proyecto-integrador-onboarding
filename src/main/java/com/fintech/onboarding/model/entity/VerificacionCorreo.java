package com.fintech.onboarding.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Verificación del correo durante el registro: se envía un código de 6 dígitos a la dirección y el
 * registro solo procede con un comprobante confirmado (demuestra que el correo existe y es del cliente).
 */
@Getter
@Setter
@Entity
@Table(name = "verificaciones_correo", indexes = {
        @Index(name = "idx_verif_correo_correo", columnList = "correo"),
        @Index(name = "idx_verif_correo_creacion", columnList = "fecha_creacion")
})
public class VerificacionCorreo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_verificacion", nullable = false, unique = true, length = 36)
    private String idVerificacion;

    @Column(nullable = false, length = 100)
    private String correo;

    @Column(name = "codigo_hash", nullable = false, length = 100)
    private String codigoHash;

    @Column(nullable = false)
    private Integer intentos;

    /** true cuando el cliente escribió el código correcto. */
    @Column(nullable = false)
    private Boolean verificado;

    /** true cuando ya se usó para un registro (o se invalidó). */
    @Column(nullable = false)
    private Boolean usado;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    @Column(name = "fecha_verificacion")
    private LocalDateTime fechaVerificacion;
}
