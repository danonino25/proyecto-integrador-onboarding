package com.fintech.onboarding.controller;

import com.fintech.onboarding.model.request.CatalogoRequest;
import com.fintech.onboarding.model.response.CatalogoResponse;
import com.fintech.onboarding.model.response.GenericResponse;
import com.fintech.onboarding.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final CatalogoService catalogoService;

    public ProductoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    /** Catálogo de Gestopago agrupado por categoría. Filtros opcionales en el cuerpo: { "categoria": "", "busqueda": "" }. */
    @PostMapping("/catalogo")
    public ResponseEntity<GenericResponse<CatalogoResponse>> catalogo(@Valid @RequestBody CatalogoRequest request) {
        CatalogoResponse catalogo = catalogoService.obtenerCatalogo(request);
        return ResponseEntity.ok(new GenericResponse<>(0, "Catálogo consultado exitosamente", catalogo));
    }
}
