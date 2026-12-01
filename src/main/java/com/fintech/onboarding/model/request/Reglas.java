package com.fintech.onboarding.model.request;

/** Expresiones regulares y mensajes compartidos por los DTOs de clientes (una sola fuente de verdad). */
public final class Reglas {
    private Reglas() {}

    /** Solo letras (con acentos y ñ) separadas por un espacio. */
    public static final String NOMBRE = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+( [A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*$";
    public static final String MSG_NOMBRE = "solo letras y espacios (sin números ni símbolos)";

    public static final String CURP = "^[A-Z][AEIOUX][A-Z]{2}\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])[HMX](AS|BC|BS|CC|CL|CM|CS|CH|DF|DG|GT|GR|HG|JC|MC|MN|MS|NT|NL|OC|PL|QT|QR|SP|SL|SR|TC|TS|TL|VZ|YN|ZS|NE)[B-DF-HJ-NP-TV-Z]{3}[A-Z\\d]\\d$";
    public static final String RFC = "^[A-ZÑ&]{3,4}\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])[A-Z\\d]{2}[A\\d]$";
    public static final String TELEFONO = "^\\d{10}$";
    public static final String TELEFONO_OPCIONAL = "^(\\d{10})?$";
    public static final String CODIGO_POSTAL = "^\\d{5}$";
    public static final String PAIS = "^[A-Z]{2}$";
    public static final String NUMERO_DOMICILIO = "^[A-Za-z0-9 \\-/]{1,10}$";
    public static final String NUMERO_DOMICILIO_OPCIONAL = "^([A-Za-z0-9 \\-/]{1,10})?$";
    public static final String TEXTO_GENERAL = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 .,#'\\-/()]+$";
    public static final String PIN = "^\\d{4}$";
    public static final String NUMERO_CUENTA = "^\\d{10}$";

    /** Mínimo 8, al menos una mayúscula, una minúscula, un número y un carácter especial; sin espacios. */
    public static final String PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,64}$";
    public static final String MSG_PASSWORD = "La contraseña debe tener de 8 a 64 caracteres, sin espacios, con al menos una mayúscula, una minúscula, un número y un carácter especial (por ejemplo ! # $ %)";
}
