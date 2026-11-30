package com.fintech.onboarding.service;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Cifrado AES-256-CBC (PKCS5) del payload que exige Gestopago en sendTx / confirmTx:
 * el JSON se cifra con SECRET_KEY e IV (ambos en Base64) y se envía en el campo "signed".
 */
public final class GestopagoCifrado {

    private GestopagoCifrado() {}

    public static String cifrar(String textoPlano, String secretKeyBase64, String ivBase64) {
        return ejecutar(Cipher.ENCRYPT_MODE, textoPlano.getBytes(StandardCharsets.UTF_8), secretKeyBase64, ivBase64, true);
    }

    public static String descifrar(String cifradoBase64, String secretKeyBase64, String ivBase64) {
        return ejecutar(Cipher.DECRYPT_MODE, Base64.getDecoder().decode(cifradoBase64), secretKeyBase64, ivBase64, false);
    }

    private static String ejecutar(int modo, byte[] datos, String clave, String iv, boolean aBase64) {
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(modo,
                    new SecretKeySpec(Base64.getDecoder().decode(clave), "AES"),
                    new IvParameterSpec(Base64.getDecoder().decode(iv)));
            byte[] salida = cipher.doFinal(datos);
            return aBase64 ? Base64.getEncoder().encodeToString(salida) : new String(salida, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible cifrar el payload para Gestopago", e);
        }
    }
}
