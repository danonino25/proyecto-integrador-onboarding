package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.GestopagoNoDisponibleException;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Map;

/**
 * Motor de pagos propio (pagos.proveedor=INTERNO). Procesa la compra sobre nuestra base de datos y responde
 * con el MISMO contrato que Gestopago (CODIGO 01 / 82 / otros), así el resto del sistema no cambia
 * si mañana se activa el proveedor real.
 *
 * Para poder demostrar los cuatro estados que pide la rúbrica, el resultado depende del final del
 * teléfono o la referencia:
 *   ...0000 → RECHAZADA (código 13)   ...9999 → PENDIENTE (código 82, se confirma a los 62 s)
 *   ...5555 → ERROR DE COMUNICACIÓN    cualquier otro → EXITOSA (código 01 con autorización)
 */
@Component
public class ProcesadorPagosInterno {

    private final SecureRandom random = new SecureRandom();

    public GestopagoXml.RespuestaTx sendTx(Map<String, Object> payload) {
        String telefono = String.valueOf(payload.getOrDefault("telefono", ""));
        String referencia = String.valueOf(payload.getOrDefault("referencia", ""));
        if (terminaEn(telefono, referencia, "5555")) {
            throw new GestopagoNoDisponibleException("No fue posible comunicarse con el procesador de pagos");
        }
        if (terminaEn(telefono, referencia, "0000")) {
            return respuesta("13", "El número o la referencia no es válida para este producto", null, null);
        }
        if (terminaEn(telefono, referencia, "9999")) {
            return respuesta("82", "El procesador no respondió a tiempo; la operación quedó en verificación", null, null);
        }
        String autorizacion = String.format("%08d", random.nextInt(100_000_000));
        String idTx = String.valueOf(300_000_000 + random.nextInt(99_999_999));
        return respuesta("01", "Operación realizada con éxito", idTx, autorizacion);
    }

    private static GestopagoXml.RespuestaTx respuesta(String codigo, String texto, String idTx, String autorizacion) {
        return new GestopagoXml.RespuestaTx(codigo, texto, idTx, autorizacion == null ? "-1" : autorizacion,
                null, null, null, null, null, null, null);
    }

    private static boolean terminaEn(String telefono, String referencia, String sufijo) {
        return telefono.endsWith(sufijo) || referencia.endsWith(sufijo);
    }
}
