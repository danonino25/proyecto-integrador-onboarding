package com.fintech.onboarding.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Bitácora obligatoria de Gestopago: "It is mandatory for the implementer to save the requests
 * and responses that are exchanged between PuntoRed and the implementer server".
 * Nunca se guardan contraseñas, tokens ni la API key.
 */
@Getter
@Setter
@Entity
@Table(name = "bitacora_gestopago")
public class BitacoraGestopago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String operacion;

    @Column(name = "upc", length = 15)
    private String upc;

    /** Payload en claro (antes de cifrar) o descripción de la petición. */
    @Column(length = 2000)
    private String solicitud;

    @Column(name = "http_status")
    private Integer httpStatus;

    @Column(length = 4000)
    private String respuesta;

    @Column(name = "duracion_ms")
    private Long duracionMs;

    @Column(nullable = false)
    private LocalDateTime fecha;
}
