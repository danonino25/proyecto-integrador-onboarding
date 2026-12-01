package com.fintech.onboarding.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Correos transaccionales con la identidad visual de PagoFácil. */
@Service
public class NotificacionService {

    private final EmailService email;
    private final String urlWeb;

    public NotificacionService(EmailService email, @Value("${app.url-web:http://localhost:5173}") String urlWeb) {
        this.email = email;
        this.urlWeb = urlWeb;
    }

    public boolean correoActivo() {
        return email.estaConfigurado();
    }

    /** Código 2FA: se envía de forma síncrona para informar si llegó. */
    public boolean enviarCodigoVerificacion(String correo, String nombre, String codigo, long minutos) {
        String html = plantilla("Tu código de verificación",
                "<p>Hola <strong>" + e(nombre) + "</strong>,</p>"
                + "<p>Usa este código para completar tu inicio de sesión en PagoFácil:</p>"
                + "<div style=\"font-size:34px;font-weight:800;letter-spacing:10px;text-align:center;color:#1d3a39;"
                + "background:#d5f2ee;border-radius:16px;padding:18px 0;margin:18px 0\">" + e(codigo) + "</div>"
                + "<p>Vence en <strong>" + minutos + " minutos</strong> y solo puede usarse una vez.</p>"
                + "<p style=\"color:#8a3b3b\">Si no fuiste tú, ignora este correo y cambia tu contraseña.</p>");
        return email.enviar(correo, nombre, "Tu código de verificación PagoFácil: " + codigo, html);
    }

    /** Código para comprobar que el correo del registro es real. Síncrono: el registro depende de que llegue. */
    public boolean enviarCodigoRegistro(String correo, String nombre, String codigo, long minutos) {
        String saludo = nombre == null ? "Hola," : "Hola <strong>" + e(nombre) + "</strong>,";
        String html = plantilla("Confirma tu correo electrónico",
                "<p>" + saludo + "</p>"
                + "<p>Estás creando tu cuenta en PagoFácil. Escribe este código en el formulario de registro para confirmar que este correo es tuyo:</p>"
                + "<div style=\"font-size:34px;font-weight:800;letter-spacing:10px;text-align:center;color:#1d3a39;"
                + "background:#d5f2ee;border-radius:16px;padding:18px 0;margin:18px 0\">" + e(codigo) + "</div>"
                + "<p>Vence en <strong>" + minutos + " minutos</strong> y solo puede usarse una vez.</p>"
                + "<p style=\"color:#8a3b3b\">Si tú no estás creando una cuenta, ignora este correo: nadie podrá registrarse con tu dirección sin este código.</p>");
        return email.enviar(correo, nombre, "Tu código para confirmar tu correo en PagoFácil: " + codigo, html);
    }

    @Async
    public void enviarBienvenida(String correo, String nombre, String numeroCuenta, BigDecimal saldoInicial) {
        String html = plantilla("¡Bienvenido a PagoFácil!",
                "<p>Hola <strong>" + e(nombre) + "</strong>,</p>"
                + "<p>Tu registro se completó correctamente y abrimos tu cuenta:</p>"
                + "<table style=\"width:100%;background:#f3fbfa;border-radius:14px;padding:14px\">"
                + fila("Número de cuenta", "•••• " + e(numeroCuenta.substring(numeroCuenta.length() - 4)))
                + fila("Saldo inicial", dinero(saldoInicial))
                + fila("Estatus", "ACTIVA")
                + fila("Usuario de acceso", e(correo))
                + "</table>"
                + "<p>Para entrar usa tu correo y contraseña; te pediremos un código de verificación en cada inicio de sesión.</p>"
                + boton("Entrar a PagoFácil", urlWeb));
        email.enviar(correo, nombre, "Tu cuenta PagoFácil está lista", html);
    }

    @Async
    public void enviarAvisoBaja(String correo, String nombre) {
        String html = plantilla("Tu cuenta fue dada de baja",
                "<p>Hola <strong>" + e(nombre) + "</strong>,</p>"
                + "<p>Tu registro en PagoFácil fue desactivado. Tus cuentas quedaron <strong>INACTIVAS</strong> y tu usuario ya no puede iniciar sesión.</p>"
                + "<p>Tu información se conserva de forma segura. Si crees que es un error, comunícate con tu ejecutivo.</p>");
        email.enviar(correo, nombre, "Aviso: tu cuenta PagoFácil fue desactivada", html);
    }

    @Async
    public void enviarAvisoCambioPassword(String correo, String nombre) {
        String html = plantilla("Cambiaste tu contraseña",
                "<p>Hola <strong>" + e(nombre) + "</strong>,</p>"
                + "<p>La contraseña de tu usuario PagoFácil se actualizó correctamente. Por seguridad cerramos tus sesiones abiertas.</p>"
                + "<p style=\"color:#8a3b3b\">Si no hiciste este cambio, comunícate de inmediato con tu ejecutivo.</p>");
        email.enviar(correo, nombre, "Tu contraseña de PagoFácil cambió", html);
    }

    @Async
    public void enviarAvisoActualizacion(String correo, String nombre) {
        String html = plantilla("Actualizamos tus datos",
                "<p>Hola <strong>" + e(nombre) + "</strong>,</p>"
                + "<p>Tu información personal en PagoFácil se actualizó correctamente.</p>"
                + "<p style=\"color:#8a3b3b\">Si no reconoces este cambio, comunícate con tu ejecutivo.</p>");
        email.enviar(correo, nombre, "Tus datos en PagoFácil se actualizaron", html);
    }

    // ---------------------------------------------------------------- plantilla

    private String plantilla(String titulo, String contenido) {
        return "<!doctype html><html><body style=\"margin:0;background:#c4f0e4;font-family:Segoe UI,Roboto,Arial,sans-serif;color:#1d3a39\">"
                + "<div style=\"max-width:560px;margin:0 auto;padding:28px 16px\">"
                + "<div style=\"background:linear-gradient(135deg,#45bdb5,#2f9e98);color:#fff;border-radius:22px 22px 0 0;padding:22px 26px\">"
                + "<div style=\"font-size:22px;font-weight:800\">PagoFácil</div>"
                + "<div style=\"opacity:.9\">" + e(titulo) + "</div></div>"
                + "<div style=\"background:#fff;border-radius:0 0 22px 22px;padding:24px 26px;line-height:1.55\">" + contenido + "</div>"
                + "<p style=\"text-align:center;color:#5c7c7a;font-size:12px;margin-top:14px\">"
                + "Este es un correo automático, no respondas a este mensaje.</p></div></body></html>";
    }

    private static String fila(String k, String v) {
        return "<tr><td style=\"color:#5c7c7a;padding:4px 0\">" + k + "</td><td style=\"text-align:right;font-weight:700\">" + v + "</td></tr>";
    }

    private static String boton(String texto, String url) {
        return "<p style=\"text-align:center;margin-top:22px\"><a href=\"" + e(url) + "\" style=\"background:#3aaea7;color:#fff;"
                + "text-decoration:none;padding:12px 26px;border-radius:999px;font-weight:700\">" + e(texto) + "</a></p>";
    }

    private static String e(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }

    private static String dinero(BigDecimal n) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX")).format(n);
    }
}
