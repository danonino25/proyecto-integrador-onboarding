package com.fintech.onboarding.controller;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.model.request.ForzarCierreSesionRequest;
import com.fintech.onboarding.model.request.LoginRequest;
import com.fintech.onboarding.model.request.VerificarOtpRequest;
import com.fintech.onboarding.model.response.DesafioOtpResponse;
import com.fintech.onboarding.model.response.GenericResponse;
import com.fintech.onboarding.model.response.LoginResponse;
import com.fintech.onboarding.model.response.PerfilSesionResponse;
import com.fintech.onboarding.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Autenticación compartida Web / Móvil con sesión única y 2FA.
 * Todos los datos viajan en el cuerpo (@RequestBody); la identidad de la sesión, en el header Authorization.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Paso 1: valida credenciales. 200 = se envió OTP; 409 = hay una sesión activa en otro dispositivo. */
    @PostMapping("/login")
    public ResponseEntity<GenericResponse<DesafioOtpResponse>> login(@Valid @RequestBody LoginRequest request) {
        DesafioOtpResponse desafio = authService.login(request);
        return ResponseEntity.ok(new GenericResponse<>(0, desafio.isRequiere2fa()
                ? "Credenciales válidas. Ingresa el código de verificación enviado a " + desafio.getDestino()
                : "Inicio de sesión exitoso", desafio));
    }

    /** Paso 1-bis: el usuario confirma cerrar la sesión del otro dispositivo; se genera un nuevo OTP. */
    @PostMapping("/forzar-cierre-sesion")
    public ResponseEntity<GenericResponse<DesafioOtpResponse>> forzarCierreSesion(@Valid @RequestBody ForzarCierreSesionRequest request) {
        DesafioOtpResponse desafio = authService.forzarCierreSesion(request);
        return ResponseEntity.ok(new GenericResponse<>(0, desafio.isRequiere2fa()
                ? "Confirmado. La sesión anterior se cerrará al validar el código enviado a " + desafio.getDestino()
                : "Inicio de sesión exitoso. Se cerró la sesión que tenías abierta en otro dispositivo.", desafio));
    }

    /** Paso 2: valida el OTP en el servidor y emite el JWT de la nueva sesión. */
    @PostMapping("/verificar-2fa")
    public ResponseEntity<GenericResponse<LoginResponse>> verificar2fa(@Valid @RequestBody VerificarOtpRequest request) {
        LoginResponse login = authService.verificar2fa(request);
        String mensaje = login.getSesionesCerradas() > 0
                ? "Inicio de sesión exitoso. Se cerró la sesión que tenías abierta en otro dispositivo."
                : "Inicio de sesión exitoso";
        return ResponseEntity.ok(new GenericResponse<>(0, mensaje, login));
    }

    @PostMapping("/logout")
    public ResponseEntity<GenericResponse<Void>> logout() {
        authService.logout(UsuarioAutenticado.actual());
        return ResponseEntity.ok(new GenericResponse<>(0, "Sesión cerrada correctamente"));
    }

    /** Devuelve el perfil y saldo vigentes; los clientes lo consultan para detectar si su sesión fue cerrada. */
    @PostMapping("/sesion")
    public ResponseEntity<GenericResponse<PerfilSesionResponse>> sesion() {
        return ResponseEntity.ok(new GenericResponse<>(0, "Sesión activa", authService.perfil(UsuarioAutenticado.actual())));
    }
}
