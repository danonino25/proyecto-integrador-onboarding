package com.fintech.onboarding.controller;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.model.request.CuentaConsultaRequest;
import com.fintech.onboarding.model.response.CuentaDetalleResponse;
import com.fintech.onboarding.model.response.GenericResponse;
import com.fintech.onboarding.model.response.SaldoResponse;
import com.fintech.onboarding.service.CuentaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Cuentas. GET /cuentas/{numeroCuenta} → POST /api/cuentas/consultar {"numeroCuenta": "1234567890"}.
 */
@RestController
@RequestMapping("/api/cuentas")
public class CuentaController {

    private final CuentaService cuentaService;

    public CuentaController(CuentaService cuentaService) {
        this.cuentaService = cuentaService;
    }

    @PostMapping("/consultar")
    public ResponseEntity<GenericResponse<CuentaDetalleResponse>> consultar(@Valid @RequestBody CuentaConsultaRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Cuenta encontrada", cuentaService.consultar(request.getNumeroCuenta(), UsuarioAutenticado.actual())));
    }

    @PostMapping("/saldo")
    public ResponseEntity<GenericResponse<SaldoResponse>> saldo(@Valid @RequestBody CuentaConsultaRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Saldo consultado", cuentaService.saldo(request.getNumeroCuenta(), UsuarioAutenticado.actual())));
    }

    @GetMapping("/activas")
    public ResponseEntity<GenericResponse<List<CuentaDetalleResponse>>> activas() {
        List<CuentaDetalleResponse> lista = cuentaService.activas(UsuarioAutenticado.actual());
        return ResponseEntity.ok(new GenericResponse<>(0, lista.size() + " cuenta(s) activas", lista));
    }
}
