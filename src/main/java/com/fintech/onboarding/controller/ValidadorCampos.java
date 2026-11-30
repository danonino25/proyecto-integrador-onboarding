package com.fintech.onboarding.controller;

import com.fintech.onboarding.exception.GestopagoNoDisponibleException;
import com.fintech.onboarding.exception.NegocioException;
import com.fintech.onboarding.exception.NoAutorizadoException;
import com.fintech.onboarding.exception.RecursoNoEncontradoException;
import com.fintech.onboarding.exception.SesionActivaException;
import com.fintech.onboarding.model.response.SesionActivaResponse;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import com.fintech.onboarding.model.response.GenericResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class ValidadorCampos {

    /**
     * Captura las fallas de Bean Validation enviadas desde los DTOs anotados con @Valid.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> dtoValidation(MethodArgumentNotValidException ex) {
        GenericResponse<Map<String, String>> genericResponse = new GenericResponse<>();
        Map<String, String> listError = new HashMap<>();
        
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            listError.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        
        genericResponse.setCodigo(1);
        genericResponse.setMensaje("Datos no validos: " + listError);
        genericResponse.setDatos(listError);
        
        return new ResponseEntity<>(genericResponse, HttpStatus.BAD_REQUEST);
    }

    /**
     * Captura excepciones de negocio personalizadas para recursos no encontrados (HTTP 404).
     */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<GenericResponse<Void>> handleRecursoNoEncontrado(RecursoNoEncontradoException ex) {
        GenericResponse<Void> response = new GenericResponse<>(1, ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    /**
     * Captura excepciones de negocio personalizadas como correos duplicados (HTTP 400/409).
     */
    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<GenericResponse<Void>> handleNegocioException(NegocioException ex) {
        GenericResponse<Void> response = new GenericResponse<>(1, ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }
    
    /**
     * El usuario ya tiene una sesión activa en otro dispositivo (HTTP 409, codigo 2).
     */
    @ExceptionHandler(SesionActivaException.class)
    public ResponseEntity<GenericResponse<SesionActivaResponse>> handleSesionActiva(SesionActivaException ex) {
        return new ResponseEntity<>(new GenericResponse<>(2, ex.getMessage(), ex.getDatos()), HttpStatus.CONFLICT);
    }

    /**
     * Sesión inválida, expirada o cerrada desde otro dispositivo (HTTP 401, codigo 3).
     */
    @ExceptionHandler(NoAutorizadoException.class)
    public ResponseEntity<GenericResponse<Void>> handleNoAutorizado(NoAutorizadoException ex) {
        return new ResponseEntity<>(new GenericResponse<>(3, ex.getMessage()), HttpStatus.UNAUTHORIZED);
    }

    /**
     * Cuerpo ausente o JSON mal formado (HTTP 400).
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<GenericResponse<Void>> handleCuerpoInvalido(HttpMessageNotReadableException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, "El cuerpo de la petición es obligatorio y debe ser un JSON válido"), HttpStatus.BAD_REQUEST);
    }

    /**
     * Método HTTP no permitido, p. ej. GET sobre un endpoint POST (HTTP 405).
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<GenericResponse<Void>> handleMetodo(HttpRequestMethodNotSupportedException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, "Método HTTP no permitido para este recurso"), HttpStatus.METHOD_NOT_ALLOWED);
    }

    /**
     * Ruta inexistente (HTTP 404).
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<GenericResponse<Void>> handleRutaInexistente(NoResourceFoundException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, "El recurso solicitado no existe"), HttpStatus.NOT_FOUND);
    }

    /**
     * Gestopago no disponible o sin catálogo (HTTP 503, codigo 7). No expone detalles técnicos.
     */
    @ExceptionHandler(GestopagoNoDisponibleException.class)
    public ResponseEntity<GenericResponse<Void>> handleGestopago(GestopagoNoDisponibleException ex) {
        return new ResponseEntity<>(new GenericResponse<>(7, ex.getMessage()), HttpStatus.SERVICE_UNAVAILABLE);
    }

    /**
     * Captura cualquier otra excepción no controlada evitando mostrar la traza técnica del servidor (HTTP 500).
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<GenericResponse<Void>> handleGeneralException(Exception ex) {
        GenericResponse<Void> response = new GenericResponse<>(1, "Ocurrió un error interno en la solicitud. Intente más tarde.");
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}