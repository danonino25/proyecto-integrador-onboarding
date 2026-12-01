package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.RecursoNoEncontradoException;
import com.fintech.onboarding.exception.ValidacionException;
import com.fintech.onboarding.model.enums.EstadoCivil;
import com.fintech.onboarding.model.enums.Sexo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * Catálogos de referencia para el registro de clientes.
 * - Países: API pública de flagcdn (nombres en español + banderas), en caché 24 h, con copia local de respaldo.
 * - Códigos postales: dataset de GeoNames (CC-BY 4.0) empaquetado; si un CP no está, se consulta la API de Zippopotam.
 */
@Service
public class CatalogoReferenciaService {

    private static final Logger log = LoggerFactory.getLogger(CatalogoReferenciaService.class);

    public record Item(String clave, String nombre) {}
    public record Pais(String clave, String nombre, String bandera) {}
    public record RangoIngreso(String clave, String nombre, BigDecimal minimo, BigDecimal maximo) {}
    public record Estado(String clave, String nombre) {}
    public record CodigoPostal(String codigoPostal, String estado, String claveEstado, String municipio, List<String> colonias, String fuente) {}

    /** Entidades federativas: clave de CURP + nombre oficial. NE = nacido en el extranjero (solo para nacimiento). */
    public static final List<Estado> ESTADOS = List.of(
            new Estado("AS", "Aguascalientes"), new Estado("BC", "Baja California"), new Estado("BS", "Baja California Sur"),
            new Estado("CC", "Campeche"), new Estado("CL", "Coahuila de Zaragoza"), new Estado("CM", "Colima"),
            new Estado("CS", "Chiapas"), new Estado("CH", "Chihuahua"), new Estado("DF", "Ciudad de México"),
            new Estado("DG", "Durango"), new Estado("GT", "Guanajuato"), new Estado("GR", "Guerrero"),
            new Estado("HG", "Hidalgo"), new Estado("JC", "Jalisco"), new Estado("MC", "Estado de México"),
            new Estado("MN", "Michoacán de Ocampo"), new Estado("MS", "Morelos"), new Estado("NT", "Nayarit"),
            new Estado("NL", "Nuevo León"), new Estado("OC", "Oaxaca"), new Estado("PL", "Puebla"),
            new Estado("QT", "Querétaro"), new Estado("QR", "Quintana Roo"), new Estado("SP", "San Luis Potosí"),
            new Estado("SL", "Sinaloa"), new Estado("SR", "Sonora"), new Estado("TC", "Tabasco"),
            new Estado("TS", "Tamaulipas"), new Estado("TL", "Tlaxcala"), new Estado("VZ", "Veracruz de Ignacio de la Llave"),
            new Estado("YN", "Yucatán"), new Estado("ZS", "Zacatecas"));
    public static final Estado EXTRANJERO = new Estado("NE", "Nacido en el extranjero");

    public static final List<RangoIngreso> RANGOS_INGRESO = List.of(
            new RangoIngreso("R1", "Hasta $5,000", new BigDecimal("0.01"), new BigDecimal("5000.00")),
            new RangoIngreso("R2", "$5,000.01 a $10,000", new BigDecimal("5000.01"), new BigDecimal("10000.00")),
            new RangoIngreso("R3", "$10,000.01 a $20,000", new BigDecimal("10000.01"), new BigDecimal("20000.00")),
            new RangoIngreso("R4", "$20,000.01 a $40,000", new BigDecimal("20000.01"), new BigDecimal("40000.00")),
            new RangoIngreso("R5", "$40,000.01 a $80,000", new BigDecimal("40000.01"), new BigDecimal("80000.00")),
            new RangoIngreso("R6", "$80,000.01 a $150,000", new BigDecimal("80000.01"), new BigDecimal("150000.00")),
            new RangoIngreso("R7", "Más de $150,000", new BigDecimal("150000.01"), new BigDecimal("9999999.99")));

    private static final String URL_PAISES = "https://flagcdn.com/es/codes.json";
    private static final Pattern PAR_JSON = Pattern.compile("\"([a-z]{2})\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private volatile List<Pais> paises;
    private volatile Instant paisesCargados = Instant.EPOCH;
    private volatile String fuentePaises = "";
    private volatile Map<String, String> codigosPostales;

    // ---------------------------------------------------------------- catálogos simples

    public List<Item> sexos() {
        return Arrays.stream(Sexo.values()).map(s -> new Item(s.name(), s.getDescripcion())).toList();
    }

    public List<Item> estadosCiviles() {
        return Arrays.stream(EstadoCivil.values()).map(e -> new Item(e.name(), e.getDescripcion())).toList();
    }

    public List<Estado> estados() { return ESTADOS; }

    public List<Estado> entidadesNacimiento() {
        List<Estado> lista = new ArrayList<>(ESTADOS);
        lista.add(EXTRANJERO);
        return lista;
    }

    public List<RangoIngreso> rangosIngreso() { return RANGOS_INGRESO; }

    public Optional<RangoIngreso> rango(String clave) {
        return RANGOS_INGRESO.stream().filter(r -> r.clave().equals(clave)).findFirst();
    }

    public boolean esEntidadValida(String clave) {
        return clave != null && (EXTRANJERO.clave().equals(clave) || ESTADOS.stream().anyMatch(e -> e.clave().equals(clave)));
    }

    public Optional<Estado> estadoPorNombre(String nombre) {
        String n = normalizar(nombre);
        return ESTADOS.stream().filter(e -> normalizar(e.nombre()).equals(n)).findFirst();
    }

    // ---------------------------------------------------------------- países (API + respaldo)

    public List<Pais> paises() {
        if (paises == null || Duration.between(paisesCargados, Instant.now()).toHours() >= 24) {
            synchronized (this) {
                if (paises == null || Duration.between(paisesCargados, Instant.now()).toHours() >= 24) cargarPaises();
            }
        }
        return paises;
    }

    public String fuentePaises() {
        paises();
        return fuentePaises;
    }

    public boolean esPaisValido(String clave) {
        return clave != null && paises().stream().anyMatch(p -> p.clave().equals(clave));
    }

    private void cargarPaises() {
        String json = null;
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(URL_PAISES)).timeout(Duration.ofSeconds(8)).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() == 200) {
                json = r.body();
                fuentePaises = "API flagcdn.com";
            }
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("[CATALOGOS] API de países no disponible ({}); se usa la copia local", e.getClass().getSimpleName());
        }
        if (json == null) {
            try {
                json = new ClassPathResource("catalogos/paises-es.json").getContentAsString(StandardCharsets.UTF_8);
                fuentePaises = "Copia local (flagcdn.com)";
            } catch (Exception e) {
                throw new IllegalStateException("No se pudo cargar el catálogo de países", e);
            }
        }
        List<Pais> lista = new ArrayList<>();
        Matcher m = PAR_JSON.matcher(json);
        while (m.find()) {
            String clave = m.group(1).toUpperCase(Locale.ROOT);
            if (clave.equals("EU") || clave.equals("UN")) continue; // organizaciones, no países
            String nombre = m.group(2).replace("\\\"", "\"");
            lista.add(new Pais(clave, nombre, "https://flagcdn.com/w40/" + m.group(1) + ".png"));
        }
        java.text.Collator collator = java.text.Collator.getInstance(Locale.forLanguageTag("es-MX"));
        lista.sort((a, b) -> collator.compare(a.nombre(), b.nombre()));
        // México primero: es el país más frecuente en el registro
        lista.stream().filter(p -> p.clave().equals("MX")).findFirst().ifPresent(mx -> { lista.remove(mx); lista.add(0, mx); });
        paises = List.copyOf(lista);
        paisesCargados = Instant.now();
        log.info("[CATALOGOS] {} países cargados desde {}", paises.size(), fuentePaises);
    }

    // ---------------------------------------------------------------- códigos postales

    public CodigoPostal codigoPostal(String cp) {
        if (cp == null || !cp.matches("\\d{5}")) {
            throw new ValidacionException("codigoPostal", "El código postal debe tener exactamente 5 dígitos");
        }
        String linea = codigosPostales().get(cp);
        if (linea != null) {
            String[] p = linea.split("\\|", -1);
            Estado estado = estadoPorNombre(nombreEstadoGeonames(p[0])).orElse(null);
            List<String> colonias = p[2].isBlank() ? List.of() : Arrays.asList(p[2].split(";"));
            return new CodigoPostal(cp, estado != null ? estado.nombre() : p[0], estado != null ? estado.clave() : null,
                    p[1], colonias, "Catálogo postal GeoNames");
        }
        return consultarZippopotam(cp)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el código postal " + cp + ". Verifícalo o captura los datos manualmente."));
    }

    private Optional<CodigoPostal> consultarZippopotam(String cp) {
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create("https://api.zippopotam.us/mx/" + cp))
                    .timeout(Duration.ofSeconds(6)).GET().build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() != 200) return Optional.empty();
            List<String> colonias = new ArrayList<>();
            Matcher m = Pattern.compile("\"place name\"\\s*:\\s*\"([^\"]+)\"").matcher(r.body());
            while (m.find()) colonias.add(m.group(1));
            Matcher e = Pattern.compile("\"state\"\\s*:\\s*\"([^\"]+)\"").matcher(r.body());
            String estadoNombre = e.find() ? e.group(1) : "";
            Estado estado = estadoPorNombre(nombreEstadoGeonames(estadoNombre)).orElse(null);
            return Optional.of(new CodigoPostal(cp, estado != null ? estado.nombre() : estadoNombre, estado != null ? estado.clave() : null,
                    "", colonias, "API Zippopotam"));
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private Map<String, String> codigosPostales() {
        if (codigosPostales == null) {
            synchronized (this) {
                if (codigosPostales == null) {
                    Map<String, String> mapa = new HashMap<>(40_000);
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(
                            new GZIPInputStream(new ClassPathResource("catalogos/codigos-postales-mx.txt.gz").getInputStream()), StandardCharsets.UTF_8))) {
                        String l;
                        while ((l = br.readLine()) != null) {
                            int i = l.indexOf('|');
                            if (i == 5) mapa.put(l.substring(0, 5), l.substring(6));
                        }
                    } catch (Exception e) {
                        log.error("[CATALOGOS] No se pudo leer el catálogo de códigos postales", e);
                    }
                    codigosPostales = mapa;
                    log.info("[CATALOGOS] {} códigos postales en memoria", mapa.size());
                }
            }
        }
        return codigosPostales;
    }

    /** GeoNames usa nombres históricos para algunos estados. */
    private static String nombreEstadoGeonames(String nombre) {
        return switch (nombre) {
            case "Distrito Federal" -> "Ciudad de México";
            case "México" -> "Estado de México";
            default -> nombre;
        };
    }

    static String normalizar(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").trim();
    }
}
