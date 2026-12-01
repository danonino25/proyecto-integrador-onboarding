package com.fintech.onboarding.model.response;

/** Resultado de enviar o confirmar el código de verificación del correo. */
public record CorreoVerificacionResponse(
        String idVerificacion,
        String correo,
        String destino,
        boolean verificado,
        boolean enviadoPorCorreo,
        long expiraEnSegundos,
        long reenviarEnSegundos,
        /** Solo si app.otp.mostrar-en-respuesta=true (pruebas locales sin servicio de correo). */
        String codigoDemo) {}
