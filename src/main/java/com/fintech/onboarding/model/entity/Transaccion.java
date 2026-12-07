package com.fintech.onboarding.model.entity;

import com.fintech.onboarding.model.enums.EstadoTransaccion;
import com.fintech.onboarding.model.enums.Plataforma;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Cada transacción enviada a Gestopago (exitosa o no). El historial muestra solo las EXITOSAS. */
@Getter
@Setter
@Entity
@Table(name = "transacciones")
public class Transaccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private Cuenta cuenta;

    @Column(name = "id_producto", nullable = false)
    private Integer idProducto;

    @Column(name = "id_servicio", nullable = false)
    private Integer idServicio;

    @Column(name = "tipo_front")
    private Integer tipoFront;

    @Column(name = "nombre_producto", nullable = false, length = 255)
    private String nombreProducto;

    @Column(nullable = false, length = 80)
    private String categoria;

    /** Teléfono capturado por el usuario. */
    @Column(nullable = false, length = 20)
    private String telefono;

    /** Valor enviado en el campo "telefono" de Gestopago (puede ser fijo según tipoFront). */
    @Column(name = "telefono_gestopago", nullable = false, length = 20)
    private String telefonoGestopago;

    @Column(nullable = false, length = 100)
    private String referencia;

    /** Importe del producto / pago (montoPago). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(precision = 12, scale = 2)
    private BigDecimal comision;

    /** Total descontado de la cuenta del usuario (monto + comisión). */
    @Column(name = "total_cargado", precision = 12, scale = 2)
    private BigDecimal totalCargado;

    @Column(nullable = false, length = 15)
    private String upc;

    /** Hora local enviada a Gestopago en formato yyyyMMddHHmmss (se reenvía igual en confirmTx). */
    @Column(name = "hora_local", nullable = false, length = 14)
    private String horaLocal;

    @Column(nullable = false, length = 25)
    private String unidad;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoTransaccion estado;

    @Column(name = "codigo_respuesta", length = 10)
    private String codigoRespuesta;

    @Column(name = "mensaje_respuesta", length = 500)
    private String mensajeRespuesta;

    /** ID_TX de Gestopago. */
    @Column(name = "id_tx_gestopago", length = 30)
    private String idTxGestopago;

    @Column(name = "numero_autorizacion", length = 60)
    private String numeroAutorizacion;

    /** PIN / código de canje que devuelve Gestopago para tarjetas de regalo. */
    @Column(name = "codigo_canje", length = 250)
    private String codigoCanje;

    @Column(name = "instrucciones", length = 2000)
    private String instrucciones;

    @Column(name = "intentos_confirmacion", nullable = false)
    private Integer intentosConfirmacion = 0;

    /** Quién procesó la operación: GESTOPAGO (API real). INTERNO solo aparece en operaciones antiguas. */
    @Column(nullable = false, length = 15)
    private String procesador = "GESTOPAGO";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Plataforma plataforma;
}
