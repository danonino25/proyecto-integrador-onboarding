package com.fintech.onboarding.service;

import com.fintech.onboarding.model.enums.Sexo;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Cálculo y validación de CURP (instructivo normativo de RENAPO) y RFC de persona física (SAT).
 * - CURP: 4 letras + AAMMDD + sexo + entidad + 3 consonantes + diferenciador + dígito verificador.
 * - RFC:  4 letras + AAMMDD + homoclave (2) + dígito verificador.
 * El diferenciador de la CURP (posición 17) lo asigna RENAPO; aquí se sugiere "0" (nacidos antes de 2000) o "A".
 */
public final class IdentidadOficial {

    private IdentidadOficial() {}

    public static final Pattern REGEX_CURP = Pattern.compile(
            "^[A-Z][AEIOUX][A-Z]{2}\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])[HMX]"
            + "(AS|BC|BS|CC|CL|CM|CS|CH|DF|DG|GT|GR|HG|JC|MC|MN|MS|NT|NL|OC|PL|QT|QR|SP|SL|SR|TC|TS|TL|VZ|YN|ZS|NE)"
            + "[B-DF-HJ-NP-TV-Z]{3}[A-Z\\d]\\d$");

    /** Persona física (13) o moral (12). */
    public static final Pattern REGEX_RFC = Pattern.compile("^([A-ZÑ&]{3,4})(\\d{2})(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])([A-Z\\d]{2})([A\\d])$");

    private static final Set<String> PARTICULAS = Set.of(
            "DA", "DAS", "DE", "DEL", "DER", "DI", "DIE", "DD", "EL", "LA", "LOS", "LAS", "LE", "LES", "MAC", "MC", "VAN", "VON", "Y");
    private static final Set<String> NOMBRES_COMUNES = Set.of("MARIA", "MA", "MA.", "M", "M.", "JOSE", "J", "J.");

    private static final Set<String> INCONVENIENTES = Set.of(
            "BACA", "BAKA", "BUEI", "BUEY", "CACA", "CACO", "CAGA", "CAGO", "CAKA", "CAKO", "COGE", "COGI", "COJA", "COJE",
            "COJI", "COJO", "COLA", "CULO", "FALO", "FETO", "GETA", "GUEI", "GUEY", "JETA", "JOTO", "KACA", "KACO", "KAGA",
            "KAGO", "KAKA", "KAKO", "KOGE", "KOGI", "KOJA", "KOJE", "KOJI", "KOJO", "KOLA", "KULO", "LILO", "LOCA", "LOCO",
            "LOKA", "LOKO", "MAME", "MAMO", "MEAR", "MEAS", "MEON", "MIAR", "MION", "MOCO", "MOKO", "MULA", "MULO", "NACA",
            "NACO", "PEDA", "PEDO", "PENE", "PIPI", "PITO", "POPO", "PUTA", "PUTO", "QULO", "RATA", "ROBA", "ROBE", "ROBO",
            "RUIN", "SENO", "TETA", "VACA", "VAGA", "VAGO", "VAKA", "VUEI", "VUEY", "WUEI", "WUEY");

    private static final String DICCIONARIO_CURP = "0123456789ABCDEFGHIJKLMNÑOPQRSTUVWXYZ";
    private static final DateTimeFormatter AAMMDD = DateTimeFormatter.ofPattern("yyMMdd");

    /** Resultado del cálculo. */
    public record Calculo(String curp, String rfc, String raizCurp, String raizRfc) {}

    // =====================================================================================  CURP

    public static Calculo calcular(String nombre, String segundoNombre, String paterno, String materno,
                                   LocalDate fechaNacimiento, Sexo sexo, String entidad) {
        String nombres = limpiar(unir(nombre, segundoNombre));
        String pat = limpiar(paterno);
        String mat = limpiar(materno);
        String nom = nombreRelevante(nombres);

        // ---- CURP
        String cuatro = "" + primeraLetra(pat) + primeraVocalInterna(pat) + (mat.isEmpty() ? 'X' : primeraLetra(mat)) + primeraLetra(nom);
        if (INCONVENIENTES.contains(cuatro)) cuatro = cuatro.charAt(0) + "X" + cuatro.substring(2);
        String raizCurp = cuatro + fechaNacimiento.format(AAMMDD) + sexo.name() + entidad
                + primeraConsonanteInterna(pat) + (mat.isEmpty() ? 'X' : primeraConsonanteInterna(mat)) + primeraConsonanteInterna(nom);
        String diecisiete = raizCurp + (fechaNacimiento.getYear() < 2000 ? '0' : 'A');
        String curp = diecisiete + digitoVerificadorCurp(diecisiete);

        // ---- RFC (persona física)
        String letrasRfc;
        if (mat.isEmpty()) {
            letrasRfc = pat.substring(0, Math.min(2, pat.length())) + nom.substring(0, Math.min(2, nom.length()));
        } else if (pat.length() <= 2) {
            letrasRfc = "" + primeraLetra(pat) + primeraLetra(mat) + nom.substring(0, Math.min(2, nom.length()));
        } else {
            letrasRfc = "" + primeraLetra(pat) + primeraVocalInterna(pat) + primeraLetra(mat) + primeraLetra(nom);
        }
        letrasRfc = (letrasRfc + "XXXX").substring(0, 4);
        if (INCONVENIENTES.contains(letrasRfc)) letrasRfc = letrasRfc.substring(0, 3) + "X";
        String raizRfc = letrasRfc + fechaNacimiento.format(AAMMDD);
        String homoclave = homoclaveRfc(pat, mat, nombres);
        String doce = raizRfc + homoclave;
        String rfc = doce + digitoVerificadorRfc(doce);

        return new Calculo(curp, rfc, raizCurp, raizRfc);
    }

    /** Dígito verificador de la CURP (posición 18). */
    public static char digitoVerificadorCurp(String diecisiete) {
        int suma = 0;
        for (int i = 0; i < 17; i++) {
            suma += DICCIONARIO_CURP.indexOf(diecisiete.charAt(i)) * (18 - i);
        }
        int digito = (10 - (suma % 10)) % 10;
        return (char) ('0' + digito);
    }

    /**
     * Valida una CURP contra los datos capturados. Devuelve un mapa campo → mensaje (vacío si todo coincide).
     */
    public static Map<String, String> validarCurp(String curp, LocalDate fechaNacimiento, Sexo sexo, String entidad,
                                                  String paterno) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (curp == null || !REGEX_CURP.matcher(curp).matches()) {
            errores.put("curp", "La CURP no tiene un formato válido (18 caracteres: 4 letras, 6 dígitos de fecha, sexo, entidad, 3 consonantes y 2 caracteres finales)");
            return errores;
        }
        if (digitoVerificadorCurp(curp.substring(0, 17)) != curp.charAt(17)) {
            errores.put("curp", "El dígito verificador de la CURP no es correcto; revisa que esté bien escrita");
        }
        if (fechaNacimiento != null && !curp.substring(4, 10).equals(fechaNacimiento.format(AAMMDD))) {
            errores.put("curp", "La fecha de la CURP (posiciones 5 a 10) no coincide con la fecha de nacimiento");
        }
        if (fechaNacimiento != null) {
            char diferenciador = curp.charAt(16);
            boolean siglo21 = fechaNacimiento.getYear() >= 2000;
            if (siglo21 != Character.isLetter(diferenciador)) {
                errores.put("curp", "El carácter 17 de la CURP debe ser " + (siglo21 ? "una letra (nacidos desde 2000)" : "un dígito (nacidos antes de 2000)"));
            }
        }
        if (sexo != null && curp.charAt(10) != sexo.name().charAt(0)) {
            errores.put("curp", "El sexo de la CURP (posición 11) no coincide con el sexo capturado");
        }
        if (entidad != null && !curp.substring(11, 13).equals(entidad)) {
            errores.put("curp", "La entidad de nacimiento de la CURP (posiciones 12 y 13) no coincide con la capturada");
        }
        String pat = limpiar(paterno);
        if (!pat.isEmpty() && curp.charAt(0) != primeraLetra(pat)) {
            errores.put("curp", "La primera letra de la CURP debe ser la inicial del apellido paterno");
        }
        return errores;
    }

    /** Valida el RFC contra la fecha de nacimiento. */
    public static Map<String, String> validarRfc(String rfc, LocalDate fechaNacimiento, String curp) {
        Map<String, String> errores = new LinkedHashMap<>();
        var m = rfc == null ? null : REGEX_RFC.matcher(rfc);
        if (m == null || !m.matches()) {
            errores.put("rfc", "El RFC no tiene un formato válido (13 caracteres para persona física: 4 letras, 6 dígitos de fecha y 3 de homoclave)");
            return errores;
        }
        String fechaRfc = m.group(2) + m.group(3) + m.group(4);
        if (fechaNacimiento != null && !fechaRfc.equals(fechaNacimiento.format(AAMMDD))) {
            errores.put("rfc", "La fecha del RFC no coincide con la fecha de nacimiento");
        }
        if (rfc.length() == 13 && curp != null && curp.length() >= 4 && rfc.charAt(0) != curp.charAt(0)) {
            errores.put("rfc", "La primera letra del RFC debe coincidir con la de la CURP");
        }
        return errores;
    }

    // =====================================================================================  RFC homoclave (SAT)

    private static String homoclaveRfc(String paterno, String materno, String nombres) {
        String completo = (paterno + " " + materno + " " + nombres).trim().replaceAll("\\s+", " ");
        StringBuilder numeros = new StringBuilder("0");
        for (char c : completo.toCharArray()) numeros.append(valorHomoclave(c));
        long suma = 0;
        for (int i = 0; i < numeros.length() - 1; i++) {
            int par = Integer.parseInt(numeros.substring(i, i + 2));
            int uno = numeros.charAt(i + 1) - '0';
            suma += (long) par * uno;
        }
        int tres = (int) (suma % 1000);
        String tabla = "123456789ABCDEFGHIJKLMNPQRSTUVWXYZ";
        return "" + tabla.charAt(tres / 34) + tabla.charAt(tres % 34);
    }

    private static String valorHomoclave(char c) {
        if (c == ' ') return "00";
        if (c >= '0' && c <= '9') return "0" + c;
        if (c == '&') return "10";
        if (c == 'Ñ') return "40";
        if (c >= 'A' && c <= 'I') return String.valueOf(11 + (c - 'A'));
        if (c >= 'J' && c <= 'R') return String.valueOf(21 + (c - 'J'));
        if (c >= 'S' && c <= 'Z') return String.valueOf(32 + (c - 'S'));
        return "00";
    }

    private static char digitoVerificadorRfc(String doce) {
        String tabla = "0123456789ABCDEFGHIJKLMN&OPQRSTUVWXYZ Ñ";
        String texto = doce.length() == 11 ? " " + doce : doce;
        int suma = 0;
        for (int i = 0; i < 12; i++) suma += tabla.indexOf(texto.charAt(i)) * (13 - i);
        int residuo = suma % 11;
        if (residuo == 0) return '0';
        int digito = 11 - residuo;
        return digito == 10 ? 'A' : (char) ('0' + digito);
    }

    // =====================================================================================  utilidades

    private static String unir(String a, String b) {
        return (a == null ? "" : a) + " " + (b == null ? "" : b);
    }

    /** Mayúsculas, sin acentos, Ñ → X (regla CURP), sin partículas ni signos. */
    static String limpiar(String texto) {
        if (texto == null) return "";
        String t = texto.toUpperCase(Locale.ROOT).replace('Ñ', '#');
        t = Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        t = t.replace('#', 'X').replaceAll("[^A-Z ]", " ").trim();
        List<String> palabras = new ArrayList<>(Arrays.asList(t.split("\\s+")));
        if (palabras.size() > 1) palabras.removeIf(PARTICULAS::contains);
        return String.join(" ", palabras).trim();
    }

    /** Si el primer nombre es José o María y hay otro, se usa el segundo. */
    private static String nombreRelevante(String nombres) {
        String[] partes = nombres.split(" ");
        if (partes.length > 1 && NOMBRES_COMUNES.contains(partes[0])) return partes[1];
        return partes[0];
    }

    private static char primeraLetra(String palabra) {
        return palabra.isEmpty() ? 'X' : palabra.charAt(0);
    }

    private static char primeraVocalInterna(String palabra) {
        String p = palabra.split(" ")[0];
        for (int i = 1; i < p.length(); i++) if ("AEIOU".indexOf(p.charAt(i)) >= 0) return p.charAt(i);
        return 'X';
    }

    private static char primeraConsonanteInterna(String palabra) {
        String p = palabra.split(" ")[0];
        for (int i = 1; i < p.length(); i++) {
            char c = p.charAt(i);
            if ("AEIOU".indexOf(c) < 0 && c >= 'A' && c <= 'Z') return c;
        }
        return 'X';
    }
}
