package com.fintech.onboarding.controller;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.model.request.*;
import com.fintech.onboarding.model.response.*;
import com.fintech.onboarding.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Clientes. Equivalencias con la especificación (el identificador viaja en el cuerpo porque el proyecto
 * prohíbe @PathVariable y @RequestParam):
 * <pre>
 * POST   /clientes        → POST   /api/clientes             (registro, público)
 * GET    /clientes        → GET    /api/clientes             (todos)
 * GET    /clientes/{id}   → POST   /api/clientes/consultar   {"id": 1}  (también curp, rfc, correo o numeroCuenta)
 * PUT    /clientes/{id}   → PUT    /api/clientes             {"id": 1, ...}
 * DELETE /clientes/{id}   → DELETE /api/clientes             {"id": 1, "motivo": "..."}  (baja lógica)
 * </pre>
 */
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @PostMapping
    public ResponseEntity<GenericResponse<RegistroClienteResponse>> registrar(@Valid @RequestBody ClienteRegistroRequest request) {
        RegistroClienteResponse r = clienteService.registrar(request);
        return new ResponseEntity<>(new GenericResponse<>(0,
                "Cliente registrado. Se abrió la cuenta " + r.cuenta().numeroCuenta() + " y se creó su usuario de acceso", r), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<GenericResponse<List<ClienteResumenResponse>>> todos() {
        List<ClienteResumenResponse> lista = clienteService.listarTodos(UsuarioAutenticado.actual());
        return ResponseEntity.ok(new GenericResponse<>(0, lista.size() + " cliente(s) encontrados", lista));
    }

    @GetMapping("/activos")
    public ResponseEntity<GenericResponse<List<ClienteResumenResponse>>> activos() {
        List<ClienteResumenResponse> lista = clienteService.activos(UsuarioAutenticado.actual());
        return ResponseEntity.ok(new GenericResponse<>(0, lista.size() + " cliente(s) activos", lista));
    }

    @PostMapping("/consultar")
    public ResponseEntity<GenericResponse<ClienteResponse>> consultar(@Valid @RequestBody ClienteConsultaRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Cliente encontrado", clienteService.consultar(request, UsuarioAutenticado.actual())));
    }

    /** Búsqueda paginada: activos, rango de fechas de registro y texto (nombre, correo, CURP, RFC). */
    @PostMapping("/buscar")
    public ResponseEntity<GenericResponse<PaginaResponse<ClienteResumenResponse>>> buscar(@Valid @RequestBody ClienteBusquedaRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Consulta realizada", clienteService.buscar(request, UsuarioAutenticado.actual())));
    }

    @PutMapping
    public ResponseEntity<GenericResponse<ClienteResponse>> actualizar(@Valid @RequestBody ClienteActualizarRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0, "Información actualizada correctamente", clienteService.actualizar(request, UsuarioAutenticado.actual())));
    }

    @DeleteMapping
    public ResponseEntity<GenericResponse<ClienteResponse>> darDeBaja(@Valid @RequestBody IdRequest request) {
        return ResponseEntity.ok(new GenericResponse<>(0,
                "Cliente dado de baja: sus cuentas quedaron INACTIVAS y su usuario fue desactivado", clienteService.darDeBaja(request, UsuarioAutenticado.actual())));
    }
}
