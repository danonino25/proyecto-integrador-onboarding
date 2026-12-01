package com.fintech.onboarding.controller;

import com.fintech.onboarding.exception.*;
import com.fintech.onboarding.model.response.GenericResponse;
import com.fintech.onboarding.model.response.SesionActivaResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Manejo global de errores: siempre responde GenericResponse { codigo, mensaje, datos } sin trazas técnicas.
 * Códigos: 1 validación/negocio · 2 sesión activa · 3 sesión inválida · 7 servicio externo · 8 duplicado ·
 * 9 acceso denegado · 10 credenciales inválidas · 11 usuario inactivo/bloqueado.
 */
@RestControllerAdvice
public class ValidadorCampos {

    private static final Logger log = LoggerFactory.getLogger(ValidadorCampos.class);
    private static final Pattern CAMPO_JSON = Pattern.compile("\\[\"([A-Za-z0-9_]+)\"\\]");

    /** Bean Validation de los DTOs (@Valid): un mensaje por campo, por ejemplo "domicilio.codigoPostal". */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> dtoValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        for (ObjectError oe : ex.getBindingResult().getGlobalErrors()) {
            errores.putIfAbsent(oe.getObjectName(), oe.getDefaultMessage());
        }
        return new ResponseEntity<>(new GenericResponse<>(1, "Datos no válidos: " + String.join("; ", errores.values()), errores), HttpStatus.BAD_REQUEST);
    }

    /** Reglas de negocio con detalle por campo (catálogos, CURP/RFC, contraseñas). */
    @ExceptionHandler(ValidacionException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> handleValidacion(ValidacionException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, ex.getMessage(), ex.getErrores()), HttpStatus.BAD_REQUEST);
    }

    /** CURP, RFC o correo repetidos (HTTP 409, codigo 8). */
    @ExceptionHandler(DuplicadoException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> handleDuplicado(DuplicadoException ex) {
        return new ResponseEntity<>(new GenericResponse<>(8, ex.getMessage(), Map.of(ex.getCampo(), ex.getMessage())), HttpStatus.CONFLICT);
    }

    /** Respaldo: la restricción UNIQUE de la BD detectó un duplicado (por ejemplo, dos registros simultáneos). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> handleIntegridad(DataIntegrityViolationException ex) {
        String detalle = String.valueOf(ex.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
        String campo = detalle.contains("curp") ? "curp" : detalle.contains("rfc") ? "rfc"
                : detalle.contains("correo") ? "correo" : detalle.contains("numero_cuenta") ? "numeroCuenta" : null;
        if (campo != null) {
            String msg = "Ya existe un registro con ese valor en " + campo;
            return new ResponseEntity<>(new GenericResponse<>(8, msg, Map.of(campo, msg)), HttpStatus.CONFLICT);
        }
        log.warn("[ERROR] Violación de integridad: {}", ex.getMostSpecificCause().getClass().getSimpleName());
        return new ResponseEntity<>(new GenericResponse<>(1, "Los datos no cumplen las restricciones de la base de datos"), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<GenericResponse<Void>> handleConcurrencia(OptimisticLockingFailureException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, "Otro usuario modificó este registro al mismo tiempo. Recarga la información e intenta de nuevo."), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<GenericResponse<Void>> handleRecursoNoEncontrado(RecursoNoEncontradoException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, ex.getMessage()), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<GenericResponse<Void>> handleNegocioException(NegocioException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, ex.getMessage()), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<GenericResponse<Void>> handleCredenciales(CredencialesInvalidasException ex) {
        return new ResponseEntity<>(new GenericResponse<>(10, ex.getMessage()), HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(UsuarioInactivoException.class)
    public ResponseEntity<GenericResponse<Void>> handleInactivo(UsuarioInactivoException ex) {
        return new ResponseEntity<>(new GenericResponse<>(11, ex.getMessage()), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<GenericResponse<Void>> handleAcceso(AccesoDenegadoException ex) {
        return new ResponseEntity<>(new GenericResponse<>(9, ex.getMessage()), HttpStatus.FORBIDDEN);
    }

    /** El usuario ya tiene una sesión activa en otro dispositivo (HTTP 409, codigo 2). */
    @ExceptionHandler(SesionActivaException.class)
    public ResponseEntity<GenericResponse<SesionActivaResponse>> handleSesionActiva(SesionActivaException ex) {
        return new ResponseEntity<>(new GenericResponse<>(2, ex.getMessage(), ex.getDatos()), HttpStatus.CONFLICT);
    }

    /** Sesión inválida, expirada o cerrada desde otro dispositivo (HTTP 401, codigo 3). */
    @ExceptionHandler(NoAutorizadoException.class)
    public ResponseEntity<GenericResponse<Void>> handleNoAutorizado(NoAutorizadoException ex) {
        return new ResponseEntity<>(new GenericResponse<>(3, ex.getMessage()), HttpStatus.UNAUTHORIZED);
    }

    /** Cuerpo ausente, JSON mal formado o un valor con tipo incorrecto (fecha, número): indica el campo. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<GenericResponse<Map<String, String>>> handleCuerpoInvalido(HttpMessageNotReadableException ex) {
        String campo = campoConError(ex);
        if (campo != null) {
            String msg = switch (campo) {
                case "fechaNacimiento", "fechaDesde", "fechaHasta" -> "La fecha no es válida; usa el formato AAAA-MM-DD";
                case "ingresoMensual", "montoPago" -> "Debe ser un número (por ejemplo 15000.50)";
                case "id", "pagina", "tamanoPagina" -> "Debe ser un número entero";
                default -> "El valor tiene un formato no válido";
            };
            return new ResponseEntity<>(new GenericResponse<>(1, "Datos no válidos: " + campo + ": " + msg, Map.of(campo, msg)), HttpStatus.BAD_REQUEST);
        }
        return new ResponseEntity<>(new GenericResponse<>(1, "El cuerpo de la petición es obligatorio y debe ser un JSON válido"), HttpStatus.BAD_REQUEST);
    }

    /**
     * Obtiene el nombre del campo que no se pudo leer. Recorre las causas y usa getPath() de la excepción de
     * Jackson (funciona con Jackson 2 y 3); como respaldo busca ["campo"] en el mensaje.
     */
    private static String campoConError(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            try {
                Object ruta = t.getClass().getMethod("getPath").invoke(t);
                if (ruta instanceof java.util.List<?> lista && !lista.isEmpty()) {
                    for (int i = lista.size() - 1; i >= 0; i--) {
                        Object ref = lista.get(i);
                        Object nombre = ref.getClass().getMethod("getPropertyName").invoke(ref);
                        if (nombre != null) return nombre.toString();
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException ignorada) {
                // La causa no es de Jackson: se revisa la siguiente.
            }
            Matcher m = CAMPO_JSON.matcher(String.valueOf(t.getMessage()));
            String encontrado = null;
            while (m.find()) encontrado = m.group(1);
            if (encontrado != null) return encontrado;
        }
        return null;
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<GenericResponse<Void>> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, "El contenido debe enviarse como JSON (Content-Type: application/json)"), HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<GenericResponse<Void>> handleMetodo(HttpRequestMethodNotSupportedException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, "Método HTTP no permitido para este recurso"), HttpStatus.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<GenericResponse<Void>> handleRutaInexistente(NoResourceFoundException ex) {
        return new ResponseEntity<>(new GenericResponse<>(1, "El recurso solicitado no existe"), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(GestopagoNoDisponibleException.class)
    public ResponseEntity<GenericResponse<Void>> handleGestopago(GestopagoNoDisponibleException ex) {
        return new ResponseEntity<>(new GenericResponse<>(7, ex.getMessage()), HttpStatus.SERVICE_UNAVAILABLE);
    }

    @ExceptionHandler(CorreoNoEnviadoException.class)
    public ResponseEntity<GenericResponse<Void>> handleCorreoNoEnviado(CorreoNoEnviadoException ex) {
        return new ResponseEntity<>(new GenericResponse<>(12, ex.getMessage()), HttpStatus.SERVICE_UNAVAILABLE);
    }

    @ExceptionHandler(DemasiadasSolicitudesException.class)
    public ResponseEntity<GenericResponse<Void>> handleDemasiadas(DemasiadasSolicitudesException ex) {
        return new ResponseEntity<>(new GenericResponse<>(13, ex.getMessage()), HttpStatus.TOO_MANY_REQUESTS);
    }

    /** Cualquier otro error: se registra en el log y el cliente recibe un mensaje genérico (HTTP 500). */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<GenericResponse<Void>> handleGeneralException(Exception ex) {
        log.error("[ERROR] No controlado", ex);
        return new ResponseEntity<>(new GenericResponse<>(1, "Ocurrió un error interno en la solicitud. Intente más tarde."), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
