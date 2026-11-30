package com.fintech.onboarding.controller;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.model.request.HistorialRequest;
import com.fintech.onboarding.model.request.PagoServicioRequest;
import com.fintech.onboarding.model.response.GenericResponse;
import com.fintech.onboarding.model.response.HistorialResponse;
import com.fintech.onboarding.model.response.PagoServicioResponse;
import com.fintech.onboarding.service.PagoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    /**
     * Envía la transacción a Gestopago. El campo datos.estadoTransaccion indica el resultado:
     * EXITOSA (codigo 0), PENDIENTE (codigo 4), RECHAZADA (codigo 5) o ERROR_COMUNICACION (codigo 6).
     */
    @PostMapping("/sendTx")
    public ResponseEntity<GenericResponse<PagoServicioResponse>> enviarTransaccion(@Valid @RequestBody PagoServicioRequest request) {
        PagoServicioResponse resultado = pagoService.procesarPagoServicio(request, UsuarioAutenticado.actual());
        GenericResponse<PagoServicioResponse> response = switch (resultado.getEstadoTransaccion()) {
            case "EXITOSA" -> new GenericResponse<>(0, "Transacción enviada a Gestopago exitosamente", resultado);
            case "PENDIENTE" -> new GenericResponse<>(4, "La transacción quedó pendiente de confirmación", resultado);
            case "RECHAZADA" -> new GenericResponse<>(5, "La transacción fue rechazada por el proveedor", resultado);
            default -> new GenericResponse<>(6, "Error de comunicación con el proveedor. No se realizó ningún cargo", resultado);
        };
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /** Historial de compras EXITOSAS del usuario de la sesión. Paginación en el cuerpo: { "pagina": 0, "tamanoPagina": 10 }. */
    @PostMapping("/historial")
    public ResponseEntity<GenericResponse<HistorialResponse>> historial(@Valid @RequestBody HistorialRequest request) {
        HistorialResponse historial = pagoService.consultarHistorial(request, UsuarioAutenticado.actual());
        return ResponseEntity.ok(new GenericResponse<>(0, "Historial consultado exitosamente", historial));
    }
}
