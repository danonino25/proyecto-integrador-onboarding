package com.fintech.onboarding.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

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
        this.brevoApiKey = brevoApiKey.trim();
        this.remitente = remitente.trim();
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
            log.warn("[CORREO] No se pudo enviar a {} por {}: {}", para, proveedor(), e.getClass().getSimpleName());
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
            log.warn("[CORREO] Brevo respondió HTTP {}", r.statusCode());
            return false;
        }
        return true;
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
