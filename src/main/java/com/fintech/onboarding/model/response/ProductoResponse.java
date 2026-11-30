package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductoResponse {
    private Integer idProducto;
    private Integer idServicio;
    private String categoria;
    private String servicio;
    private String nombre;
    private String descripcion;
    /** Precio final; null cuando el cliente captura el monto (pago de servicios). */
    private BigDecimal precio;
    /** Comisión de Gestopago en pagos de servicio (se suma al monto capturado). */
    private BigDecimal comision;
    private BigDecimal montoMinimo;
    private BigDecimal montoMaximo;
    private boolean montoFijo;
    /** TELEFONO, REFERENCIA o NINGUNO: indica qué dato debe capturar el cliente. */
    private String tipoReferencia;
    private String urlImagen;
}
