package com.fintech.onboarding.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Producto/servicio que el distribuidor puede vender, tal como lo entrega
 * getProductList.do de Gestopago. La documentación exige guardar el catálogo en BD
 * (máximo 3 descargas al día) y nunca consultarlo directo desde el frontend.
 */
@Getter
@Setter
@Entity
@Table(name = "productos")
public class Producto {

    public static final String FUENTE_GESTOPAGO = "GESTOPAGO";
    public static final String FUENTE_LOCAL = "LOCAL";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_producto", nullable = false)
    private Integer idProducto;

    @Column(name = "id_servicio", nullable = false)
    private Integer idServicio;

    /** idCatTipoServicio de Gestopago (2 = Telcel, 5 = Pago de servicios, 11 = Entretenimiento, ...). */
    @Column(name = "id_cat_tipo_servicio")
    private Integer idCatTipoServicio;

    /** tipoFront de Gestopago: 1 = recarga con precio final, 2 = pago de servicio con referencia. */
    @Column(name = "tipo_front")
    private Integer tipoFront;

    @Column(nullable = false, length = 80)
    private String categoria;

    /** Nombre del servicio (atributo "servicio" del XML). */
    @Column(length = 255)
    private String servicio;

    /** Nombre del producto (atributo "producto" del XML). */
    @Column(nullable = false, length = 255)
    private String nombre;

    /** Leyenda / instrucciones del proveedor. */
    @Column(length = 2000)
    private String descripcion;

    /** tipoFront 1: precio final. Null cuando el cliente captura el monto (tipoFront 2). */
    @Column(precision = 12, scale = 2)
    private BigDecimal precio;

    /** tipoFront 2: comisión que cobra Gestopago por la operación. */
    @Column(precision = 12, scale = 2)
    private BigDecimal comision;

    @Column(name = "monto_minimo", precision = 12, scale = 2)
    private BigDecimal montoMinimo;

    @Column(name = "monto_maximo", precision = 12, scale = 2)
    private BigDecimal montoMaximo;

    /** TELEFONO (recargas), REFERENCIA (pago de servicios) o NINGUNO (tarjetas de regalo / PIN). */
    @Column(name = "tipo_referencia", nullable = false, length = 20)
    private String tipoReferencia;

    @Column(name = "url_imagen", length = 255)
    private String urlImagen;

    /** LOCAL (catálogo propio en la base de datos: import.sql / Supabase) o GESTOPAGO (descargado de getProductList.do). */
    @Column(nullable = false, length = 15)
    private String fuente;

    @Column(nullable = false)
    private Boolean activo;
}
