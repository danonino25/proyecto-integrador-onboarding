package com.fintech.onboarding.controller;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.model.request.CambiarPasswordRequest;
import com.fintech.onboarding.model.request.IdRequest;
import com.fintech.onboarding.model.response.GenericResponse;
import com.fintech.onboarding.model.response.UsuarioDetalleResponse;
import com.fintech.onboarding.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Usuarios de acceso.
 * GET /usuarios/{id}          → POST /api/usuarios/consultar {"id": 1}
 * PUT /usuarios/{id}/password → PUT  /api/usuarios/password  {"id": 1, "passwordActual": "...", ...}
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/consultar")
    public ResponseEntity<GenericResponse<UsuarioDetalleResponse>> consultar(@Valid @RequestBody IdRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Usuario encontrado", usuarioService.consultar(request.getId(), UsuarioAutenticado.actual())));
    }

    @PutMapping("/password")
    public ResponseEntity<GenericResponse<UsuarioDetalleResponse>> cambiarPassword(@Valid @RequestBody CambiarPasswordRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Contraseña actualizada. Cerramos tus otras sesiones por seguridad.",
                usuarioService.cambiarPassword(request, UsuarioAutenticado.actual())));
    }
}
