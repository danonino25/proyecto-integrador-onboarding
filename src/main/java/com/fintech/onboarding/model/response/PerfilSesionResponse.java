package com.fintech.onboarding.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/** Datos del usuario y de su sesión vigente (sin información sensible). */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerfilSesionResponse {
    private Long idUsuario;
    /** null para usuarios EJECUTIVO. */
    private Long idCliente;
    /** CLIENTE o EJECUTIVO: las apps muestran el panel correspondiente. */
    private String rol;
    private String nombre;
    private String email;
    private String plataforma;
    private LocalDateTime inicioSesion;
    private LocalDateTime expiraSesion;
    private List<CuentaResponse> cuentas;
}
