package com.fintech.onboarding.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Envío de correo con dos proveedores:
 * 1) Brevo (API HTTP) si existe BREVO_API_KEY. Funciona en Render, cuyo plan gratuito bloquea los puertos SMTP.
 * 2) SMTP (spring.mail.*) si está configurado; útil en local con Gmail y contraseña de aplicación.
 * Sin proveedor, el correo solo se registra en el log y el flujo continúa.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final String brevoApiKey;
    private final String remitente;
    private final String nombreRemitente;
    private final ObjectProvider<JavaMailSender> smtp;
    private final String smtpHost;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public EmailService(@Value("${app.correo.brevo-api-key:}") String brevoApiKey,
                        @Value("${app.correo.remitente:}") String remitente,
                        @Value("${app.correo.nombre-remitente:PagoFácil}") String nombreRemitente,
                        @Value("${spring.mail.host:}") String smtpHost,
                        ObjectProvider<JavaMailSender> smtp) {
        this.brevoApiKey = limpiarClave(brevoApiKey);
        this.remitente = limpiarRemitente(remitente);
        this.nombreRemitente = nombreRemitente;
        this.smtpHost = smtpHost.trim();
        this.smtp = smtp;
    }

    public boolean estaConfigurado() {
        return !remitente.isEmpty() && (!brevoApiKey.isEmpty() || !smtpHost.isEmpty());
    }

    public String proveedor() {
        if (!estaConfigurado()) return "SOLO_LOG";
        return brevoApiKey.isEmpty() ? "SMTP" : "BREVO";
    }

    /** Envía un correo HTML. Devuelve true si el proveedor lo aceptó; nunca lanza excepción. */
    public boolean enviar(String para, String nombrePara, String asunto, String html) {
        if (!estaConfigurado()) {
            log.info("[CORREO] (sin proveedor configurado) Para: {} | Asunto: {}", para, asunto);
            return false;
        }
        try {
            boolean ok = brevoApiKey.isEmpty() ? enviarSmtp(para, asunto, html) : enviarBrevo(para, nombrePara, asunto, html);
            if (ok) log.info("[CORREO] Enviado por {} a {} | {}", proveedor(), para, asunto);
            return ok;
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("[CORREO] No se pudo enviar a {} por {}: {} - {}", para, proveedor(), e.getClass().getSimpleName(), e.getMessage());
            if ("SMTP".equals(proveedor())) {
                log.warn("[CORREO] Si el servidor está en Render (plan gratuito), los puertos SMTP están bloqueados: usa Brevo (BREVO_API_KEY + MAIL_FROM).");
            }
            return false;
        }
    }

    private boolean enviarBrevo(String para, String nombrePara, String asunto, String html) throws Exception {
        String cuerpo = "{\"sender\":{\"name\":" + json(nombreRemitente) + ",\"email\":" + json(remitente) + "},"
                + "\"to\":[{\"email\":" + json(para) + ",\"name\":" + json(nombrePara == null ? para : nombrePara) + "}],"
                + "\"subject\":" + json(asunto) + ",\"htmlContent\":" + json(html) + "}";
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(12))
                .header("api-key", brevoApiKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() / 100 != 2) {
            log.warn("[CORREO] Brevo rechazó el envío: HTTP {} {} -> {}", r.statusCode(), recortar(r.body()), pista(r.statusCode(), r.body()));
            return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- diagnóstico al arrancar

    /**
     * Revisa la configuración del correo al iniciar y deja en el log la causa exacta de cualquier problema
     * (clave inválida, IP no autorizada en Brevo, remitente sin verificar), para no descubrirlo hasta que un cliente se registre.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void diagnosticarAlIniciar() {
        Thread hilo = new Thread(this::diagnosticar, "diagnostico-correo");
        hilo.setDaemon(true);
        hilo.start();
    }

    void diagnosticar() {
        try {
            if (!estaConfigurado()) {
                log.warn("[CORREO] Sin proveedor de correo (falta {}). Los códigos solo se imprimirán en este log.",
                        remitente.isEmpty() ? "MAIL_FROM" : "BREVO_API_KEY o MAIL_HOST");
                return;
            }
            if (!remitente.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                log.error("[CORREO] MAIL_FROM no es un correo válido: '{}'. Debe ser solo la dirección, por ejemplo pagofacil@tudominio.com", remitente);
            }
            String dominio = remitente.substring(remitente.indexOf('@') + 1).toLowerCase(Locale.ROOT);
            if (Set.of("gmail.com", "hotmail.com", "outlook.com", "live.com", "yahoo.com", "icloud.com").contains(dominio)) {
                log.warn("[CORREO] El remitente {} es de un correo gratuito: Gmail/Outlook pueden mandarlo a spam. Revisa la carpeta de spam o usa un dominio propio autenticado en Brevo.", remitente);
            }
            if (!"BREVO".equals(proveedor())) {
                log.info("[CORREO] Proveedor SMTP ({}) con remitente {}", smtpHost, remitente);
                return;
            }
            if (brevoApiKey.startsWith("xsmtpsib-")) {
                log.error("[CORREO] BREVO_API_KEY tiene la clave SMTP de Brevo (xsmtpsib-...). Se necesita una API key (empieza con xkeysib-): Brevo -> SMTP & API -> API Keys -> Generate a new API key.");
                return;
            }
            HttpResponse<String> cuenta = getBrevo("/v3/account");
            if (cuenta.statusCode() / 100 != 2) {
                log.error("[CORREO] Brevo rechazó la API key: HTTP {} {} -> {}", cuenta.statusCode(), recortar(cuenta.body()), pista(cuenta.statusCode(), cuenta.body()));
                return;
            }
            HttpResponse<String> remitentes = getBrevo("/v3/senders");
            if (remitentes.statusCode() / 100 == 2) {
                String cuerpo = remitentes.body();
                Matcher m = Pattern.compile("\"email\"\\s*:\\s*\"" + Pattern.quote(remitente) + "\"", Pattern.CASE_INSENSITIVE).matcher(cuerpo);
                if (!m.find()) {
                    log.error("[CORREO] El remitente {} NO está registrado en Brevo. Agrégalo y confírmalo en Brevo -> Senders, domains & dedicated IPs -> Senders, o cambia MAIL_FROM por uno verificado.", remitente);
                    return;
                }
                String alrededor = cuerpo.substring(m.end(), Math.min(cuerpo.length(), m.end() + 200));
                if (alrededor.matches("(?s)[^}]*\"active\"\\s*:\\s*false.*")) {
                    log.error("[CORREO] El remitente {} está registrado en Brevo pero SIN verificar: abre el correo de confirmación que Brevo envió a esa dirección.", remitente);
                    return;
                }
            }
            log.info("[CORREO] Brevo listo: API key válida y remitente {} verificado.", remitente);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("[CORREO] No se pudo revisar la configuración de Brevo: {} - {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }

    private HttpResponse<String> getBrevo(String ruta) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.brevo.com" + ruta))
                .timeout(Duration.ofSeconds(12))
                .header("api-key", brevoApiKey)
                .header("Accept", "application/json")
                .GET()
                .build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    /** Traduce los errores típicos de Brevo a la acción que hay que hacer. */
    static String pista(int status, String cuerpo) {
        String c = cuerpo == null ? "" : cuerpo.toLowerCase(Locale.ROOT);
        if (c.contains("unrecognised ip") || c.contains("unrecognized ip") || c.contains("ip address")) {
            return "Brevo bloquea la IP del servidor: en Brevo -> Security -> Authorised IPs desactiva el bloqueo de IPs desconocidas (Render cambia de IP).";
        }
        if (c.contains("permission_denied") || c.contains("not authorized for resource")) {
            return "La API key tiene permisos restringidos y no puede enviar correos: en Brevo -> SMTP & API -> API Keys genera una clave "
                    + "nueva con acceso completo (o con el permiso 'Transactional emails'), ponla en BREVO_API_KEY y vuelve a desplegar.";
        }
        if (status == 401 || c.contains("key not found") || c.contains("unauthorized")) {
            return "La API key no es válida: genera una nueva en Brevo -> SMTP & API -> API Keys (empieza con xkeysib-) y ponla en BREVO_API_KEY.";
        }
        if (c.contains("sender") || c.contains("not valid") || c.contains("not verified")) {
            return "El remitente (MAIL_FROM) no está verificado en Brevo: confírmalo en Senders, domains & dedicated IPs -> Senders.";
        }
        if (c.contains("not activated") || (c.contains("account") && c.contains("activ"))) {
            return "La cuenta de Brevo aún no está activada para enviar correos transaccionales: revisa los avisos del panel de Brevo.";
        }
        if (status == 402) return "La cuenta de Brevo no tiene créditos de envío disponibles.";
        if (status == 429) return "Se alcanzó el límite de envíos de Brevo; intenta más tarde.";
        return "Revisa la configuración de Brevo.";
    }

    private static String recortar(String s) {
        if (s == null) return "";
        s = s.replaceAll("\\s+", " ");
        return s.length() > 300 ? s.substring(0, 300) + "…" : s;
    }

    /** Acepta la clave aunque se haya pegado con comillas, espacios o con el prefijo "api-key:". */
    static String limpiarClave(String clave) {
        String c = clave == null ? "" : clave.trim();
        if (c.toLowerCase(Locale.ROOT).startsWith("api-key:")) c = c.substring(8).trim();
        return c.replaceAll("^[\"']+|[\"']+$", "").trim();
    }

    /** Acepta "PagoFácil <correo@dominio>" o el correo entre comillas: se queda solo con la dirección. */
    static String limpiarRemitente(String remitente) {
        String r = remitente == null ? "" : remitente.trim().replaceAll("^[\"']+|[\"']+$", "").trim();
        Matcher m = Pattern.compile("<([^>]+)>").matcher(r);
        return m.find() ? m.group(1).trim() : r;
    }

    private boolean enviarSmtp(String para, String asunto, String html) throws Exception {
        JavaMailSender sender = smtp.getIfAvailable();
        if (sender == null) return false;
        MimeMessage mensaje = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mensaje, false, StandardCharsets.UTF_8.name());
        helper.setFrom(remitente, nombreRemitente);
        helper.setTo(para);
        helper.setSubject(asunto);
        helper.setText(html, true);
        sender.send(mensaje);
        return true;
    }

    private static String json(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }
}
