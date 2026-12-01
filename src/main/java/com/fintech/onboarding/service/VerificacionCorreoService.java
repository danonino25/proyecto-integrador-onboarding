package com.fintech.onboarding.service;

import com.fintech.onboarding.exception.*;
import com.fintech.onboarding.model.entity.VerificacionCorreo;
import com.fintech.onboarding.model.request.CorreoConfirmacionRequest;
import com.fintech.onboarding.model.request.CorreoVerificacionRequest;
import com.fintech.onboarding.model.response.CorreoVerificacionResponse;
import com.fintech.onboarding.repository.ClienteRepository;
import com.fintech.onboarding.repository.UsuarioRepository;
import com.fintech.onboarding.repository.VerificacionCorreoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.naming.NameNotFoundException;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verifica que el correo del registro sea real y del cliente:
 * 1) formato, dominio existente que recibe correo (registro MX en DNS) y que no sea un correo temporal;
 * 2) que no esté registrado;
 * 3) se envía un código de 6 dígitos a esa dirección y el registro exige el comprobante confirmado.
 */
@Service
public class VerificacionCorreoService {

    private static final Logger log = LoggerFactory.getLogger(VerificacionCorreoService.class);
    private static final int INTENTOS_MAXIMOS = 5;
    private static final int SEGUNDOS_ENTRE_ENVIOS = 60;
    private static final int ENVIOS_POR_HORA = 5;
    private static final int MINUTOS_PARA_REGISTRARSE = 30;

    /** Servicios de correo temporal/desechable: no permiten comprobar la identidad del cliente. */
    private static final Set<String> DESECHABLES = Set.of(
            "mailinator.com", "guerrillamail.com", "guerrillamail.net", "sharklasers.com", "10minutemail.com",
            "temp-mail.org", "tempmail.com", "tempmail.net", "tempail.com", "yopmail.com", "yopmail.net", "trashmail.com",
            "getnada.com", "nada.email", "dispostable.com", "maildrop.cc", "throwawaymail.com", "fakeinbox.com",
            "mintemail.com", "emailondeck.com", "mohmal.com", "burnermail.io", "mailnesia.com", "spamgourmet.com",
            "mytemp.email", "tempr.email", "discard.email", "moakt.com", "emailfake.com", "fakemail.net", "mailcatch.com",
            "inboxkitten.com", "temp-mail.io", "1secmail.com", "mail.tm", "minuteinbox.com");

    /** Errores de dedo frecuentes en dominios populares. */
    private static final Map<String, String> TYPOS = Map.ofEntries(
            Map.entry("gmial.com", "gmail.com"), Map.entry("gmai.com", "gmail.com"), Map.entry("gmal.com", "gmail.com"),
            Map.entry("gamil.com", "gmail.com"), Map.entry("gmail.co", "gmail.com"), Map.entry("gmail.con", "gmail.com"),
            Map.entry("gmail.om", "gmail.com"), Map.entry("gnail.com", "gmail.com"),
            Map.entry("hotmial.com", "hotmail.com"), Map.entry("hotmal.com", "hotmail.com"), Map.entry("hotmail.con", "hotmail.com"),
            Map.entry("hotmai.com", "hotmail.com"), Map.entry("hotamil.com", "hotmail.com"),
            Map.entry("outlok.com", "outlook.com"), Map.entry("outllok.com", "outlook.com"), Map.entry("outlook.con", "outlook.com"),
            Map.entry("yaho.com", "yahoo.com"), Map.entry("yahoo.con", "yahoo.com"), Map.entry("yhoo.com", "yahoo.com"),
            Map.entry("icloud.con", "icloud.com"), Map.entry("iclod.com", "icloud.com"));

    private static final Set<String> TLD_RESERVADOS = Set.of("test", "example", "invalid", "localhost", "local");

    private final VerificacionCorreoRepository repositorio;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificacionService notificaciones;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, ResultadoDns> cacheDns = new ConcurrentHashMap<>();

    @Value("${app.verificacion-correo.minutos-expiracion:10}")
    private long minutosCodigo;

    @Value("${app.verificacion-correo.validar-dns:true}")
    private boolean validarDns;

    @Value("${app.otp.mostrar-en-respuesta:false}")
    private boolean mostrarCodigo;

    private record ResultadoDns(Boolean recibeCorreo, Instant consultado) {}

    public VerificacionCorreoService(VerificacionCorreoRepository repositorio, ClienteRepository clienteRepository,
                                     UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                                     NotificacionService notificaciones) {
        this.repositorio = repositorio;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificaciones = notificaciones;
    }

    // ---------------------------------------------------------------- 1. enviar código

    @Transactional
    public CorreoVerificacionResponse enviarCodigo(CorreoVerificacionRequest request) {
        String correo = request.getCorreo().trim().toLowerCase(Locale.ROOT);
        validarDireccion(correo);

        if (clienteRepository.existsByCorreoIgnoreCase(correo) || usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoDuplicadoException();
        }

        LocalDateTime ahora = LocalDateTime.now();
        repositorio.findFirstByCorreoIgnoreCaseOrderByFechaCreacionDesc(correo).ifPresent(ultima -> {
            long transcurridos = Duration.between(ultima.getFechaCreacion(), ahora).getSeconds();
            if (transcurridos < SEGUNDOS_ENTRE_ENVIOS) {
                throw new DemasiadasSolicitudesException("Ya enviamos un código a ese correo. Espera "
                        + (SEGUNDOS_ENTRE_ENVIOS - transcurridos) + " segundos para pedir otro.");
            }
        });
        if (repositorio.countByCorreoIgnoreCaseAndFechaCreacionAfter(correo, ahora.minusHours(1)) >= ENVIOS_POR_HORA) {
            throw new DemasiadasSolicitudesException("Alcanzaste el límite de " + ENVIOS_POR_HORA
                    + " códigos por hora para ese correo. Intenta más tarde.");
        }

        // Solo vale el último código enviado.
        repositorio.findByCorreoIgnoreCaseAndUsadoFalse(correo).forEach(v -> v.setUsado(true));

        String codigo = String.format("%06d", random.nextInt(1_000_000));
        VerificacionCorreo v = new VerificacionCorreo();
        v.setIdVerificacion(UUID.randomUUID().toString());
        v.setCorreo(correo);
        v.setCodigoHash(passwordEncoder.encode(codigo));
        v.setIntentos(0);
        v.setVerificado(false);
        v.setUsado(false);
        v.setFechaCreacion(ahora);
        v.setFechaExpiracion(ahora.plusMinutes(minutosCodigo));
        repositorio.save(v);

        String nombre = request.getNombre() == null || request.getNombre().isBlank() ? null : request.getNombre().trim();
        boolean enviado = notificaciones.enviarCodigoRegistro(correo, nombre, codigo, minutosCodigo);
        if (!enviado && notificaciones.correoActivo()) {
            // El correo ya pasó todas las validaciones: si el proveedor lo rechaza es un problema del servidor
            // (la causa exacta queda en el log con la etiqueta [CORREO]), no de la dirección del cliente.
            throw new CorreoNoEnviadoException("El servicio de correo de PagoFácil no está disponible en este momento y no pudimos enviarte el código. "
                    + "Tu correo está bien escrito; intenta de nuevo en unos minutos.");
        }
        if (!enviado) {
            // Sin proveedor de correo (solo en desarrollo local): el código queda en la consola del backend.
            log.info("[REGISTRO] Código de verificación para {}: {} -> vence en {} min", correo, codigo, minutosCodigo);
        }

        return new CorreoVerificacionResponse(v.getIdVerificacion(), correo, enmascarar(correo), false, enviado,
                minutosCodigo * 60, SEGUNDOS_ENTRE_ENVIOS, mostrarCodigo ? codigo : null);
    }

    // ---------------------------------------------------------------- 2. confirmar código

    @Transactional(noRollbackFor = NegocioException.class)
    public CorreoVerificacionResponse confirmar(CorreoConfirmacionRequest request) {
        VerificacionCorreo v = repositorio.findByIdVerificacion(request.getIdVerificacion().trim())
                .filter(x -> !Boolean.TRUE.equals(x.getUsado()))
                .orElseThrow(() -> new NegocioException("Ese código ya no es válido. Solicita uno nuevo."));

        if (Boolean.TRUE.equals(v.getVerificado())) {
            return respuestaVerificada(v);
        }
        if (v.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            v.setUsado(true);
            throw new NegocioException("El código expiró. Solicita uno nuevo.");
        }
        if (!passwordEncoder.matches(request.getCodigo(), v.getCodigoHash())) {
            v.setIntentos(v.getIntentos() + 1);
            int restantes = INTENTOS_MAXIMOS - v.getIntentos();
            if (restantes <= 0) {
                v.setUsado(true);
                throw new NegocioException("Superaste los intentos permitidos. Solicita un código nuevo.");
            }
            throw new NegocioException("Código incorrecto. Te quedan " + restantes + " intento(s).");
        }
        v.setVerificado(true);
        v.setFechaVerificacion(LocalDateTime.now());
        log.info("[REGISTRO] Correo {} verificado", v.getCorreo());
        return respuestaVerificada(v);
    }

    // ---------------------------------------------------------------- 3. usar en el registro

    /** Exige un comprobante confirmado para ese correo y lo marca como usado (dentro de la transacción del registro). */
    @Transactional
    public void consumir(String idVerificacion, String correo) {
        VerificacionCorreo v = repositorio.findByIdVerificacion(idVerificacion == null ? "" : idVerificacion.trim()).orElse(null);
        if (v == null || Boolean.TRUE.equals(v.getUsado()) || !Boolean.TRUE.equals(v.getVerificado())
                || !v.getCorreo().equalsIgnoreCase(correo)) {
            throw new ValidacionException("correo", "Verifica tu correo electrónico con el código que te enviamos antes de crear la cuenta");
        }
        if (v.getFechaVerificacion().plusMinutes(MINUTOS_PARA_REGISTRARSE).isBefore(LocalDateTime.now())) {
            v.setUsado(true);
            throw new ValidacionException("correo", "La verificación de tu correo venció (" + MINUTOS_PARA_REGISTRARSE
                    + " minutos). Solicita un código nuevo.");
        }
        v.setUsado(true);
    }

    /** Limpieza diaria de verificaciones de más de 2 días. */
    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void limpiar() {
        List<VerificacionCorreo> viejas = repositorio.findAll().stream()
                .filter(v -> v.getFechaCreacion().isBefore(LocalDateTime.now().minusDays(2))).toList();
        repositorio.deleteAll(viejas);
    }

    // ---------------------------------------------------------------- validación de la dirección

    void validarDireccion(String correo) {
        int arroba = correo.lastIndexOf('@');
        String local = correo.substring(0, arroba);
        String dominio = correo.substring(arroba + 1);
        if (local.startsWith(".") || local.endsWith(".") || local.contains("..") || dominio.contains("..")
                || dominio.startsWith("-") || dominio.startsWith(".")) {
            throw new ValidacionException("correo", "El correo no tiene un formato válido (ejemplo: nombre@dominio.com)");
        }
        String sugerido = TYPOS.get(dominio);
        if (sugerido != null) {
            throw new ValidacionException("correo", "Revisa el dominio de tu correo. ¿Quisiste decir " + local + "@" + sugerido + "?");
        }
        String tld = dominio.substring(dominio.lastIndexOf('.') + 1);
        if (TLD_RESERVADOS.contains(tld) || dominio.equals("example.com") || dominio.equals("example.org") || dominio.equals("example.net")) {
            throw new ValidacionException("correo", "Usa un correo real: " + dominio + " es un dominio de ejemplo que no recibe correos");
        }
        if (DESECHABLES.contains(dominio)) {
            throw new ValidacionException("correo", "No se permiten correos temporales o desechables. Usa tu correo personal.");
        }
        if (validarDns && Boolean.FALSE.equals(recibeCorreo(dominio))) {
            throw new ValidacionException("correo", "El dominio " + dominio + " no existe o no recibe correos. Revisa que esté bien escrito.");
        }
    }

    /**
     * Consulta el DNS: TRUE si el dominio tiene registro MX (o A, como respaldo según RFC 5321), FALSE si no existe
     * o declara "no recibo correo" (MX nulo), null si el DNS no respondió (en ese caso no se bloquea el registro).
     */
    private Boolean recibeCorreo(String dominio) {
        ResultadoDns cache = cacheDns.get(dominio);
        // Un "sí recibe" se guarda 6 h; un "no recibe" solo 10 min (por si fue un error temporal del DNS).
        if (cache != null && cache.consultado().isAfter(Instant.now().minus(
                Boolean.TRUE.equals(cache.recibeCorreo()) ? Duration.ofHours(6) : Duration.ofMinutes(10)))) {
            return cache.recibeCorreo();
        }
        Boolean resultado;
        Hashtable<String, String> env = new Hashtable<>();
        env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
        env.put("com.sun.jndi.dns.timeout.initial", "2500");
        env.put("com.sun.jndi.dns.timeout.retries", "1");
        DirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            // Cada tipo de registro se consulta por separado: pedir MX, A y AAAA juntos a veces regresa vacío
            // (le pasaba a gmail.com) y el correo se rechazaba por error. Se reintenta el MX una vez.
            Attribute mx = consultar(ctx, dominio, "MX");
            if (mx == null) mx = consultar(ctx, dominio, "MX");
            if (mx != null && mx.size() > 0) {
                boolean mxNulo = mx.size() == 1 && String.valueOf(mx.get()).trim().matches("0\\s+\\.?");
                resultado = !mxNulo;
            } else {
                resultado = consultar(ctx, dominio, "A") != null || consultar(ctx, dominio, "AAAA") != null;
            }
        } catch (NameNotFoundException e) {
            resultado = false;
        } catch (NamingException | RuntimeException e) {
            log.warn("[REGISTRO] No se pudo consultar el DNS de {}: {}", dominio, e.getClass().getSimpleName());
            return null;
        } finally {
            if (ctx != null) try { ctx.close(); } catch (NamingException ignorada) { /* sin acción */ }
        }
        cacheDns.put(dominio, new ResultadoDns(resultado, Instant.now()));
        return resultado;
    }

    private static Attribute consultar(DirContext ctx, String dominio, String tipo) throws NamingException {
        Attribute a = ctx.getAttributes(dominio, new String[]{tipo}).get(tipo);
        return a != null && a.size() > 0 ? a : null;
    }

    private CorreoVerificacionResponse respuestaVerificada(VerificacionCorreo v) {
        return new CorreoVerificacionResponse(v.getIdVerificacion(), v.getCorreo(), enmascarar(v.getCorreo()), true, true,
                0, 0, null);
    }

    private static String enmascarar(String email) {
        int arroba = email.indexOf('@');
        if (arroba <= 1) return email;
        return email.charAt(0) + "*".repeat(Math.max(1, arroba - 2)) + email.charAt(arroba - 1) + email.substring(arroba);
    }
}
