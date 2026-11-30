package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CatalogoResponse {

    /** CATALOGO_PAGOFACIL (base de datos) o GESTOPAGO_API (catálogo sincronizado de Gestopago). */
    private String fuente;
    private int totalProductos;
    private LocalDateTime ultimaSincronizacion;
    /** Mensaje para el usuario cuando los datos no provienen de Gestopago. */
    private String aviso;
    private List<Categoria> categorias;

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Categoria {
        private String nombre;
        private String urlImagen;
        private List<ProductoResponse> productos;
    }
}
