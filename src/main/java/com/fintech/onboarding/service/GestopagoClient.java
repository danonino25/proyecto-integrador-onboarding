package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.GestopagoNoDisponibleException;
import com.fintech.onboarding.exception.GestopagoSinRespuestaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Cliente HTTP de la API de Gestopago (PuntoRed), según su documentación de Postman:
 * <ul>
 *   <li>POST /sistema/app/jwt-gp/authenticate/ (form-urlencoded) → token Bearer válido 24 h.</li>
 *   <li>GET  /sistema/service/getProductList.do → catálogo XML (máximo 3 llamadas al día).</li>
 *   <li>POST /sistema/service/sendTx.do y confirmTx.do (form: random + signed AES-256) → XML.</li>
 * </ul>
 * El token y el contador de descargas se guardan en disco para no exceder los límites aunque se reinicie el backend.
 */
@Component
public class GestopagoClient {

    private static final Logger log = LoggerFactory.getLogger(GestopagoClient.class);
    private static final Pattern TOKEN_JSON = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");
    private static final Duration VIGENCIA_TOKEN = Duration.ofHours(23);

    private final String baseUrl;
    private final String idDistribuidor;
    private final String codigoDispositivo;
    private final String password;
    private final String apiKey;
    private final String secretKey;
    private final String iv;
    private final Duration timeoutLectura;
    private final int maxDescargasDiarias;
    private final Path cacheDir;
    private final HttpClient http;
    private final BitacoraGestopagoService bitacora;

    private String token;
    private long tokenObtenidoEn;

    public GestopagoClient(@Value("${gestopago.base-url}") String baseUrl,
                           @Value("${gestopago.id-distribuidor:}") String idDistribuidor,
                           @Value("${gestopago.codigo-dispositivo:}") String codigoDispositivo,
                           @Value("${gestopago.password:}") String password,
                           @Value("${gestopago.api-key:}") String apiKey,
                           @Value("${gestopago.secret-key:}") String secretKey,
                           @Value("${gestopago.iv:}") String iv,
                           @Value("${gestopago.timeout-conexion-ms:10000}") long timeoutConexionMs,
                           @Value("${gestopago.timeout-lectura-ms:65000}") long timeoutLecturaMs,
                           @Value("${gestopago.catalogo.max-descargas-diarias:2}") int maxDescargasDiarias,
                           @Value("${gestopago.cache-dir:./.gestopago-cache}") String cacheDir,
                           BitacoraGestopagoService bitacora) {
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.idDistribuidor = idDistribuidor;
        this.codigoDispositivo = codigoDispositivo;
        this.password = password;
        this.apiKey = apiKey;
        this.secretKey = secretKey;
        this.iv = iv;
        this.timeoutLectura = Duration.ofMillis(timeoutLecturaMs);
        this.maxDescargasDiarias = maxDescargasDiarias;
        this.cacheDir = Path.of(cacheDir);
        this.bitacora = bitacora;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeoutConexionMs)).build();
    }

    public String getBaseUrl() { return baseUrl; }

    public boolean credencialesConfiguradas() {
        return !idDistribuidor.isBlank() && !codigoDispositivo.isBlank() && !password.isBlank()
                && !secretKey.isBlank() && !iv.isBlank();
    }

    // ------------------------------------------------------------------ Token

    private synchronized String token(boolean renovar) {
        if (!credencialesConfiguradas()) {
            throw new GestopagoNoDisponibleException("Faltan las credenciales de Gestopago (archivo gestopago.properties)");
        }
        long ahora = System.currentTimeMillis();
        if (!renovar && token != null && ahora - tokenObtenidoEn < VIGENCIA_TOKEN.toMillis()) return token;

        Path archivo = cacheDir.resolve("token.txt");
        if (!renovar && Files.exists(archivo)) {
            try {
                String[] lineas = Files.readString(archivo).split("\n", 2);
                long obtenido = Long.parseLong(lineas[0].trim());
                if (ahora - obtenido < VIGENCIA_TOKEN.toMillis() && lineas.length == 2 && !lineas[1].isBlank()) {
                    token = lineas[1].trim();
                    tokenObtenidoEn = obtenido;
                    return token;
                }
            } catch (IOException | RuntimeException e) {
                log.warn("[GESTOPAGO] Caché de token ilegible, se solicitará uno nuevo");
            }
        }

        String form = formulario(Map.of("idDistribuidor", idDistribuidor, "codigoDispositivo", codigoDispositivo, "password", password));
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/sistema/app/jwt-gp/authenticate/"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-API-Key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> res = enviar(req, "authenticate", null, "idDistribuidor=" + idDistribuidor + ", codigoDispositivo=" + codigoDispositivo);
        Matcher m = TOKEN_JSON.matcher(res.body() == null ? "" : res.body());
        if (res.statusCode() != 200 || !res.body().contains("\"success\":true") || !m.find()) {
            throw new GestopagoNoDisponibleException("Gestopago rechazó las credenciales del distribuidor (HTTP " + res.statusCode() + ")");
        }
        token = m.group(1);
        tokenObtenidoEn = ahora;
        try {
            Files.createDirectories(cacheDir);
            Files.writeString(archivo, ahora + "\n" + token);
        } catch (IOException e) {
            log.warn("[GESTOPAGO] No se pudo guardar el token en caché: {}", e.getMessage());
        }
        log.info("[GESTOPAGO] Token obtenido (vigencia 24 h)");
        return token;
    }

    // ------------------------------------------------------------------ Catálogo

    /** Hay cupo para llamar getProductList hoy sin arriesgar el bloqueo de la IP. */
    public synchronized boolean puedeDescargarCatalogo() {
        return descargasDeHoy() < maxDescargasDiarias;
    }

    public synchronized String descargarCatalogo() {
        if (!puedeDescargarCatalogo()) {
            throw new GestopagoNoDisponibleException("Se alcanzó el límite diario de descargas del catálogo de Gestopago");
        }
        registrarDescarga();
        HttpResponse<String> res = getAutenticado("/sistema/service/getProductList.do", "getProductList");
        return res.body();
    }

    private int descargasDeHoy() {
        try {
            Path f = cacheDir.resolve("descargas-catalogo.txt");
            if (!Files.exists(f)) return 0;
            String[] partes = Files.readString(f).trim().split("\\s+");
            return partes[0].equals(LocalDate.now().toString()) ? Integer.parseInt(partes[1]) : 0;
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    private void registrarDescarga() {
        try {
            Files.createDirectories(cacheDir);
            Files.writeString(cacheDir.resolve("descargas-catalogo.txt"), LocalDate.now() + " " + (descargasDeHoy() + 1));
        } catch (IOException e) {
            log.warn("[GESTOPAGO] No se pudo registrar la descarga del catálogo: {}", e.getMessage());
        }
    }

    private HttpResponse<String> getAutenticado(String ruta, String operacion) {
        HttpResponse<String> res = enviar(peticionGet(ruta, token(false)), operacion, null, "GET " + ruta);
        if (res.statusCode() == 403) { // token expirado: se renueva una sola vez
            res = enviar(peticionGet(ruta, token(true)), operacion, null, "GET " + ruta + " (token renovado)");
        }
        return res;
    }

    private HttpRequest peticionGet(String ruta, String bearer) {
        return HttpRequest.newBuilder(URI.create(baseUrl + ruta))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + bearer)
                .header("X-API-Key", apiKey)
                .GET().build();
    }

    // ------------------------------------------------------------------ sendTx / confirmTx

    public GestopagoXml.RespuestaTx sendTx(Map<String, Object> payload) {
        return transaccion("/sistema/service/sendTx.do", "sendTx", payload);
    }

    public GestopagoXml.RespuestaTx confirmTx(Map<String, Object> payload) {
        return transaccion("/sistema/service/confirmTx.do", "confirmTx", payload);
    }

    private GestopagoXml.RespuestaTx transaccion(String ruta, String operacion, Map<String, Object> payload) {
        String json = aJson(payload);
        String upc = String.valueOf(payload.get("upc"));
        String signed = GestopagoCifrado.cifrar(json, secretKey, iv);

        HttpResponse<String> res = enviar(peticionPost(ruta, token(false), signed), operacion, upc, json);
        if (res.statusCode() == 403) { // token expirado: Gestopago no procesó la operación, se reintenta con uno nuevo
            res = enviar(peticionPost(ruta, token(true), signed), operacion, upc, json + " (token renovado)");
        }
        if (res.statusCode() != 200 || res.body() == null || res.body().isBlank()) {
            throw new GestopagoNoDisponibleException("Gestopago respondió HTTP " + res.statusCode() + " en " + operacion);
        }
        return GestopagoXml.leerTransaccion(res.body());
    }

    private HttpRequest peticionPost(String ruta, String bearer, String signed) {
        String form = formulario(Map.of("random", String.valueOf(System.currentTimeMillis()), "signed", signed));
        return HttpRequest.newBuilder(URI.create(baseUrl + ruta))
                .timeout(timeoutLectura)
                .header("Authorization", "Bearer " + bearer)
                .header("X-API-Key", apiKey)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
    }

    // ------------------------------------------------------------------ HTTP + bitácora

    /**
     * Envía la petición y la registra en la bitácora.
     * - Sin conexión (no se envió nada) → GestopagoNoDisponibleException.
     * - Enviada pero sin respuesta a tiempo → GestopagoSinRespuestaException (resultado incierto).
     */
    private HttpResponse<String> enviar(HttpRequest req, String operacion, String upc, String solicitudLog) {
        long inicio = System.currentTimeMillis();
        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String cuerpoLog = "authenticate".equals(operacion) ? "(token omitido en bitácora)" : res.body();
            bitacora.registrar(operacion, upc, solicitudLog, res.statusCode(), cuerpoLog, System.currentTimeMillis() - inicio);
            return res;
        } catch (HttpConnectTimeoutException | ConnectException | UnknownHostException e) {
            bitacora.registrar(operacion, upc, solicitudLog, null, "SIN CONEXION: " + e.getClass().getSimpleName(), System.currentTimeMillis() - inicio);
            throw new GestopagoNoDisponibleException("No fue posible conectar con Gestopago", e);
        } catch (HttpTimeoutException e) {
            bitacora.registrar(operacion, upc, solicitudLog, null, "TIMEOUT sin respuesta", System.currentTimeMillis() - inicio);
            throw new GestopagoSinRespuestaException("Gestopago no respondió a tiempo", e);
        } catch (IOException e) {
            bitacora.registrar(operacion, upc, solicitudLog, null, "ERROR E/S: " + e.getClass().getSimpleName(), System.currentTimeMillis() - inicio);
            throw new GestopagoSinRespuestaException("Se perdió la comunicación con Gestopago", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GestopagoNoDisponibleException("La comunicación con Gestopago fue interrumpida", e);
        }
    }

    private static String formulario(Map<String, String> campos) {
        return campos.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    /** Serializa el payload plano (texto y números) a JSON. */
    static String aJson(Map<String, Object> payload) {
        Map<String, Object> ordenado = new LinkedHashMap<>(payload);
        return ordenado.entrySet().stream().map(e -> {
            Object v = e.getValue();
            String valor = (v instanceof Number n)
                    ? (n instanceof BigDecimal bd ? bd.toPlainString() : n.toString())
                    : "\"" + String.valueOf(v).replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
            return "\"" + e.getKey() + "\":" + valor;
        }).collect(Collectors.joining(",", "{", "}"));
    }
}
