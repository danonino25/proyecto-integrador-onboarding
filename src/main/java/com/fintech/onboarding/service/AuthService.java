package com.fintech.onboarding.service;

import com.fintech.onboarding.config.JwtService;
import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.exception.CorreoNoEnviadoException;
import com.fintech.onboarding.exception.CredencialesInvalidasException;
import com.fintech.onboarding.exception.NegocioException;
import com.fintech.onboarding.exception.NoAutorizadoException;
import com.fintech.onboarding.exception.SesionActivaException;
import com.fintech.onboarding.exception.UsuarioInactivoException;
import com.fintech.onboarding.model.entity.DesafioOtp;
import com.fintech.onboarding.model.entity.Sesion;
import com.fintech.onboarding.model.entity.Usuario;
import com.fintech.onboarding.model.enums.Plataforma;
import com.fintech.onboarding.model.request.ForzarCierreSesionRequest;
import com.fintech.onboarding.model.request.LoginRequest;
import com.fintech.onboarding.model.request.VerificarOtpRequest;
import com.fintech.onboarding.model.response.*;
import com.fintech.onboarding.repository.CuentaRepository;
import com.fintech.onboarding.repository.DesafioOtpRepository;
import com.fintech.onboarding.repository.SesionRepository;
import com.fintech.onboarding.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * Autenticación compartida Web/Móvil:
 * 1) login valida credenciales y detecta sesión activa en otro dispositivo;
 * 2) se genera un OTP de 6 dígitos (2FA) validado en el servidor;
 * 3) al verificar el OTP se cierra la sesión previa (si se confirmó) y se emite el JWT.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos";
    private static final int MAX_INTENTOS_LOGIN = 5;
    private static final int MINUTOS_BLOQUEO = 15;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final UsuarioRepository usuarioRepository;
    private final CuentaRepository cuentaRepository;
    private final SesionRepository sesionRepository;
    private final DesafioOtpRepository desafioOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificacionService notificaciones;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.jwt.minutos-expiracion}")
    private long minutosSesion;

    @Value("${app.otp.minutos-expiracion}")
    private long minutosOtp;

    @Value("${app.otp.intentos-maximos}")
    private int intentosMaximos;

    @Value("${app.otp.mostrar-en-respuesta}")
    private boolean mostrarOtpEnRespuesta;

    /** false (por defecto): el correo ya se verificó con un código en el registro; el login no pide otro. */
    @Value("${app.auth.doble-factor:false}")
    private boolean dobleFactor;

    public AuthService(UsuarioRepository usuarioRepository, CuentaRepository cuentaRepository,
                       SesionRepository sesionRepository, DesafioOtpRepository desafioOtpRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, NotificacionService notificaciones) {
        this.usuarioRepository = usuarioRepository;
        this.cuentaRepository = cuentaRepository;
        this.sesionRepository = sesionRepository;
        this.desafioOtpRepository = desafioOtpRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.notificaciones = notificaciones;
    }

    // ------------------------------------------------------------------ Paso 1: credenciales

    @Transactional(noRollbackFor = {SesionActivaException.class, CredencialesInvalidasException.class, UsuarioInactivoException.class})
    public DesafioOtpResponse login(LoginRequest request) {
        return iniciarDesafio(request.getUsuario(), request.getPassword(),
                Plataforma.valueOf(request.getPlataforma()), Boolean.TRUE.equals(request.getForzarCierre()));
    }

    @Transactional(noRollbackFor = {CredencialesInvalidasException.class, UsuarioInactivoException.class})
    public DesafioOtpResponse forzarCierreSesion(ForzarCierreSesionRequest request) {
        return iniciarDesafio(request.getUsuario(), request.getPassword(),
                Plataforma.valueOf(request.getPlataforma()), true);
    }

    private DesafioOtpResponse iniciarDesafio(String email, String password, Plataforma plataforma, boolean forzarCierre) {
        // 1) El usuario debe existir (mismo mensaje que contraseña incorrecta para no revelar qué correos existen)
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(email.trim())
                .orElseThrow(() -> new CredencialesInvalidasException(CREDENCIALES_INVALIDAS));

        // 2) Bloqueo temporal por intentos fallidos (protección contra fuerza bruta)
        LocalDateTime ahora = LocalDateTime.now();
        if (usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(ahora)) {
            long minutos = Math.max(1, java.time.Duration.between(ahora, usuario.getBloqueadoHasta()).toMinutes() + 1);
            throw new UsuarioInactivoException("Tu usuario está bloqueado temporalmente por varios intentos fallidos. Intenta de nuevo en " + minutos + " minuto(s).");
        }

        // 3) Credenciales correctas
        if (usuario.getPassword() == null || !passwordEncoder.matches(password, usuario.getPassword())) {
            int intentos = usuario.getIntentosFallidos() + 1;
            usuario.setIntentosFallidos(intentos);
            if (intentos >= MAX_INTENTOS_LOGIN) {
                usuario.setIntentosFallidos(0);
                usuario.setBloqueadoHasta(ahora.plusMinutes(MINUTOS_BLOQUEO));
                throw new UsuarioInactivoException("Superaste " + MAX_INTENTOS_LOGIN + " intentos fallidos. Tu usuario se bloqueó por " + MINUTOS_BLOQUEO + " minutos.");
            }
            throw new CredencialesInvalidasException(CREDENCIALES_INVALIDAS + ". Te quedan " + (MAX_INTENTOS_LOGIN - intentos) + " intento(s).");
        }

        // 4) Usuario activo (un cliente dado de baja queda con su usuario inactivo)
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new UsuarioInactivoException("Tu usuario está inactivo porque el cliente fue dado de baja. Comunícate con tu ejecutivo.");
        }
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);

        List<Sesion> activas = sesionesVigentes(usuario.getId());
        if (!activas.isEmpty() && !forzarCierre) {
            throw sesionActiva(activas.get(0));
        }

        if (!dobleFactor) {
            // Sin segundo factor: la identidad del correo se comprobó al registrarse. Se abre la sesión de inmediato
            // (cerrando la del otro dispositivo si el usuario lo confirmó).
            LoginResponse sesion = abrirSesion(usuario, plataforma, activas);
            return DesafioOtpResponse.builder()
                    .requiere2fa(false)
                    .destino(enmascararEmail(usuario.getCorreo()))
                    .cerraraSesionPrevia(!activas.isEmpty())
                    .sesion(sesion)
                    .build();
        }

        // Un solo desafío pendiente por usuario: se invalidan los anteriores.
        desafioOtpRepository.findByUsuarioIdAndUsadoFalse(usuario.getId())
                .forEach(d -> d.setUsado(true));

        String codigo = String.format("%06d", random.nextInt(1_000_000));
        DesafioOtp desafio = new DesafioOtp();
        desafio.setIdDesafio(UUID.randomUUID().toString());
        desafio.setUsuario(usuario);
        desafio.setCodigoHash(passwordEncoder.encode(codigo));
        desafio.setPlataforma(plataforma);
        desafio.setForzarCierre(forzarCierre && !activas.isEmpty());
        desafio.setIntentos(0);
        desafio.setUsado(false);
        desafio.setFechaExpiracion(LocalDateTime.now().plusMinutes(minutosOtp));
        desafioOtpRepository.save(desafio);

        if (!notificaciones.correoActivo()) {
            // Solo en desarrollo local sin proveedor de correo: el código queda en la consola del backend.
            log.info("[2FA] Código OTP para {} ({}): {}  -> vence en {} min", usuario.getCorreo(), plataforma, codigo, minutosOtp);
        }
        String nombre = usuario.getCliente() != null ? usuario.getCliente().getNombre() : "Ejecutivo";
        boolean enviado = notificaciones.enviarCodigoVerificacion(usuario.getCorreo(), nombre, codigo, minutosOtp);
        if (!enviado && notificaciones.correoActivo()) {
            // Con servicio de correo configurado, un envío fallido no debe dejar al usuario esperando un código que no llegará.
            throw new CorreoNoEnviadoException("No pudimos enviarte el código de verificación por correo. Intenta de nuevo en unos minutos.");
        }

        return DesafioOtpResponse.builder()
                .requiere2fa(true)
                .idDesafio(desafio.getIdDesafio())
                .destino(enmascararEmail(usuario.getCorreo()))
                .enviadoPorCorreo(enviado)
                .expiraEnSegundos(minutosOtp * 60)
                .intentosPermitidos(intentosMaximos)
                .cerraraSesionPrevia(desafio.getForzarCierre())
                .otpDemo(mostrarOtpEnRespuesta ? codigo : null)
                .build();
    }

    // ------------------------------------------------------------------ Paso 2: verificación OTP

    @Transactional(noRollbackFor = {NegocioException.class, SesionActivaException.class})
    public LoginResponse verificar2fa(VerificarOtpRequest request) {
        DesafioOtp desafio = desafioOtpRepository.findByIdDesafio(request.getIdDesafio())
                .filter(d -> !Boolean.TRUE.equals(d.getUsado()))
                .orElseThrow(() -> new NegocioException("El código ya no es válido. Inicia sesión de nuevo."));

        if (desafio.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            desafio.setUsado(true);
            throw new NegocioException("El código de verificación expiró. Inicia sesión de nuevo.");
        }

        if (!passwordEncoder.matches(request.getCodigo(), desafio.getCodigoHash())) {
            desafio.setIntentos(desafio.getIntentos() + 1);
            int restantes = intentosMaximos - desafio.getIntentos();
            if (restantes <= 0) {
                desafio.setUsado(true);
                throw new NegocioException("Superaste el número de intentos permitidos. Inicia sesión de nuevo.");
            }
            throw new NegocioException("Código incorrecto. Te quedan " + restantes + " intento(s).");
        }
        desafio.setUsado(true);

        Usuario usuario = desafio.getUsuario();
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new UsuarioInactivoException("Tu usuario está inactivo. Comunícate con tu ejecutivo.");
        }
        Plataforma plataforma = desafio.getPlataforma();

        // Regla de sesión única: se revisa de nuevo por si alguien inició sesión mientras tanto.
        List<Sesion> activas = sesionesVigentes(usuario.getId());
        if (!activas.isEmpty() && !Boolean.TRUE.equals(desafio.getForzarCierre())) {
            throw sesionActiva(activas.get(0));
        }
        return abrirSesion(usuario, plataforma, activas);
    }

    /** Cierra las sesiones previas indicadas, crea la nueva sesión y emite su JWT. */
    private LoginResponse abrirSesion(Usuario usuario, Plataforma plataforma, List<Sesion> activas) {
        LocalDateTime ahora = LocalDateTime.now();
        String motivo = "Se inició sesión desde " + describir(plataforma) + " el " + ahora.format(FORMATO_FECHA) + ".";
        activas.forEach(s -> cerrar(s, motivo));
        if (!activas.isEmpty()) {
            log.info("[SESION] {} sesión(es) previa(s) de {} cerrada(s) por nuevo inicio en {}", activas.size(), usuario.getCorreo(), plataforma);
        }

        Sesion sesion = new Sesion();
        sesion.setUsuario(usuario);
        sesion.setIdSesion(UUID.randomUUID().toString());
        sesion.setPlataforma(plataforma);
        sesion.setActiva(true);
        sesion.setFechaInicio(ahora);
        sesion.setFechaExpiracion(ahora.plusMinutes(minutosSesion));
        sesionRepository.save(sesion);
        usuario.setUltimoAcceso(ahora);

        String token = jwtService.generarToken(usuario.getId(), usuario.getCorreo(), sesion.getIdSesion(),
                plataforma, usuario.getRol(), usuario.getCliente() != null ? usuario.getCliente().getId() : null, sesion.getFechaExpiracion());

        return LoginResponse.builder()
                .token(token)
                .tipoToken("Bearer")
                .sesionesCerradas(activas.size())
                .perfil(construirPerfil(usuario, sesion))
                .build();
    }

    // ------------------------------------------------------------------ Sesión vigente / logout

    @Transactional
    public void logout(UsuarioAutenticado actual) {
        sesionRepository.findByIdSesion(actual.idSesion())
                .filter(Sesion::estaVigente)
                .ifPresent(s -> cerrar(s, "Cerraste sesión en " + describir(s.getPlataforma()) + "."));
    }

    @Transactional(readOnly = true)
    public PerfilSesionResponse perfil(UsuarioAutenticado actual) {
        Sesion sesion = sesionRepository.findByIdSesion(actual.idSesion())
                .filter(Sesion::estaVigente)
                .orElseThrow(() -> new NoAutorizadoException("Tu sesión ya no está activa. Inicia sesión de nuevo."));
        return construirPerfil(sesion.getUsuario(), sesion);
    }

    // ------------------------------------------------------------------ utilidades

    /** Sesiones activas del usuario; las que ya vencieron se marcan como cerradas. */
    private List<Sesion> sesionesVigentes(Long idUsuario) {
        List<Sesion> activas = sesionRepository.findByUsuarioIdAndActivaTrue(idUsuario);
        activas.stream().filter(s -> !s.estaVigente()).forEach(s -> cerrar(s, "La sesión expiró."));
        return activas.stream().filter(Sesion::estaVigente).toList();
    }

    private void cerrar(Sesion sesion, String motivo) {
        sesion.setActiva(false);
        sesion.setFechaCierre(LocalDateTime.now());
        sesion.setMotivoCierre(motivo);
    }

    private SesionActivaException sesionActiva(Sesion sesion) {
        SesionActivaResponse datos = SesionActivaResponse.builder()
                .sesionActiva(true)
                .plataformaActiva(sesion.getPlataforma().name())
                .fechaInicio(sesion.getFechaInicio())
                .accionRequerida("Confirma el cierre de la sesión anterior con POST /api/auth/forzar-cierre-sesion")
                .build();
        return new SesionActivaException("Ya tienes una sesión activa en " + describir(sesion.getPlataforma())
                + " desde el " + sesion.getFechaInicio().format(FORMATO_FECHA)
                + ". Para continuar debes cerrar esa sesión.", datos);
    }

    private PerfilSesionResponse construirPerfil(Usuario usuario, Sesion sesion) {
        List<CuentaResponse> cuentas = (usuario.getCliente() == null ? java.util.List.<com.fintech.onboarding.model.entity.Cuenta>of() : cuentaRepository.findByClienteIdOrderByIdAsc(usuario.getCliente().getId())).stream()
                .map(c -> new CuentaResponse(c.getNumeroCuenta(), c.getSaldo(), c.estaActiva()))
                .toList();
        return PerfilSesionResponse.builder()
                .idUsuario(usuario.getId())
                .idCliente(usuario.getCliente() != null ? usuario.getCliente().getId() : null)
                .rol(usuario.getRol().name())
                .nombre(usuario.getNombreMostrar())
                .email(usuario.getCorreo())
                .plataforma(sesion.getPlataforma().name())
                .inicioSesion(sesion.getFechaInicio())
                .expiraSesion(sesion.getFechaExpiracion())
                .cuentas(cuentas)
                .build();
    }

    private static String describir(Plataforma plataforma) {
        return plataforma == Plataforma.WEB ? "la Web" : "la app móvil";
    }

    private static String enmascararEmail(String email) {
        int arroba = email.indexOf('@');
        if (arroba <= 1) return email;
        return email.charAt(0) + "*".repeat(Math.max(1, arroba - 2)) + email.charAt(arroba - 1) + email.substring(arroba);
    }
}
