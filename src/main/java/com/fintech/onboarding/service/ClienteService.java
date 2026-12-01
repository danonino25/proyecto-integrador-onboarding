package com.fintech.onboarding.service;

import com.fintech.onboarding.config.UsuarioAutenticado;
import com.fintech.onboarding.exception.*;
import com.fintech.onboarding.model.entity.*;
import com.fintech.onboarding.model.enums.EstadoCivil;
import com.fintech.onboarding.model.enums.EstatusCuenta;
import com.fintech.onboarding.model.enums.Rol;
import com.fintech.onboarding.model.enums.Sexo;
import com.fintech.onboarding.model.request.*;
import com.fintech.onboarding.model.response.*;
import com.fintech.onboarding.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.*;

/**
 * Onboarding de clientes persona física: registro con creación automática de cuenta y usuario,
 * consultas, actualización (sin tocar CURP, RFC ni número de cuenta) y baja lógica en cascada.
 */
@Service
public class ClienteService {

    private static final Logger log = LoggerFactory.getLogger(ClienteService.class);

    private final ClienteRepository clienteRepository;
    private final CuentaRepository cuentaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;
    private final CatalogoReferenciaService catalogos;
    private final ControlAcceso acceso;
    private final PasswordEncoder passwordEncoder;
    private final NotificacionService notificaciones;
    private final VerificacionCorreoService verificacionCorreo;
    private final BigDecimal saldoInicial;
    private final SecureRandom random = new SecureRandom();

    public ClienteService(ClienteRepository clienteRepository, CuentaRepository cuentaRepository,
                          UsuarioRepository usuarioRepository, SesionRepository sesionRepository,
                          CatalogoReferenciaService catalogos, ControlAcceso acceso, PasswordEncoder passwordEncoder,
                          NotificacionService notificaciones, VerificacionCorreoService verificacionCorreo,
                          @Value("${app.cuentas.saldo-inicial:1000.00}") BigDecimal saldoInicial) {
        if (saldoInicial.signum() < 0) {
            throw new IllegalStateException("app.cuentas.saldo-inicial no puede ser negativo");
        }
        this.clienteRepository = clienteRepository;
        this.cuentaRepository = cuentaRepository;
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
        this.catalogos = catalogos;
        this.acceso = acceso;
        this.passwordEncoder = passwordEncoder;
        this.notificaciones = notificaciones;
        this.verificacionCorreo = verificacionCorreo;
        this.saldoInicial = saldoInicial;
    }

    // =====================================================================  1. Registro + 2. cuenta + 6. usuario

    @Transactional
    public RegistroClienteResponse registrar(ClienteRegistroRequest r) {
        normalizar(r);
        r.setCurp(r.getCurp().trim().toUpperCase(Locale.ROOT));
        r.setRfc(r.getRfc().trim().toUpperCase(Locale.ROOT));

        Map<String, String> errores = validarDatos(r);
        if (!r.getPassword().equals(r.getConfirmarPassword())) {
            errores.put("confirmarPassword", "Las contraseñas no coinciden");
        }
        Sexo sexo = Sexo.valueOf(r.getSexo());
        IdentidadOficial.validarCurp(r.getCurp(), r.getFechaNacimiento(), sexo, r.getEntidadNacimiento(), r.getApellidoPaterno())
                .forEach(errores::putIfAbsent);
        IdentidadOficial.validarRfc(r.getRfc(), r.getFechaNacimiento(), r.getCurp()).forEach(errores::putIfAbsent);
        if (!errores.isEmpty()) throw new ValidacionException(errores);

        // Unicidad (también garantizada por restricciones UNIQUE en la base de datos)
        if (clienteRepository.existsByCurp(r.getCurp())) throw new CurpDuplicadaException();
        if (clienteRepository.existsByRfc(r.getRfc())) throw new RfcDuplicadoException();
        if (clienteRepository.existsByCorreoIgnoreCase(r.getCorreo()) || usuarioRepository.existsByCorreoIgnoreCase(r.getCorreo())) {
            throw new CorreoDuplicadoException();
        }

        // El correo debe haberse comprobado con el código enviado a esa dirección (demuestra que existe y es del cliente).
        verificacionCorreo.consumir(r.getIdVerificacionCorreo(), r.getCorreo());

        Cliente cliente = new Cliente();
        cliente.setCurp(r.getCurp());
        cliente.setRfc(r.getRfc());
        aplicarDatos(cliente, r);
        cliente.setActivo(true);
        LocalDateTime aceptacion = LocalDateTime.now();
        cliente.setVersionTerminos(DocumentosLegales.VERSION_TERMINOS);
        cliente.setFechaAceptaTerminos(aceptacion);
        cliente.setVersionPrivacidad(DocumentosLegales.VERSION_PRIVACIDAD);
        cliente.setFechaAceptaPrivacidad(aceptacion);

        Domicilio domicilio = new Domicilio();
        domicilio.setCliente(cliente);
        aplicarDomicilio(domicilio, r.getDomicilio());
        cliente.setDomicilio(domicilio);
        clienteRepository.save(cliente);

        // Cuenta bancaria automática: número único, saldo inicial del sistema, estatus ACTIVA
        Cuenta cuenta = new Cuenta();
        cuenta.setCliente(cliente);
        cuenta.setNumeroCuenta(generarNumeroCuenta());
        cuenta.setSaldo(saldoInicial);
        cuenta.setEstatus(EstatusCuenta.ACTIVA);
        cuenta.setPin(r.getPin());
        cuentaRepository.save(cuenta);
        cliente.getCuentas().add(cuenta);

        // Usuario de acceso automático: correo como usuario, contraseña BCrypt, activo
        Usuario usuario = new Usuario();
        usuario.setCliente(cliente);
        usuario.setCorreo(cliente.getCorreo());
        usuario.setPassword(passwordEncoder.encode(r.getPassword()));
        usuario.setRol(Rol.CLIENTE);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);

        log.info("[ONBOARDING] Cliente {} registrado con cuenta {}", cliente.getId(), cuenta.getNumeroCuenta());
        boolean correo = notificaciones.correoActivo();
        notificaciones.enviarBienvenida(cliente.getCorreo(), cliente.getNombre(), cuenta.getNumeroCuenta(), cuenta.getSaldo());

        return new RegistroClienteResponse(cliente.getId(), cliente.getNombreCompleto(), cliente.getCorreo(),
                ClienteMapper.cuenta(cuenta), usuario.getId(), correo);
    }

    // =====================================================================  3. Consultas

    @Transactional(readOnly = true)
    public ClienteResponse consultar(ClienteConsultaRequest r, UsuarioAutenticado actor) {
        Cliente cliente;
        String criterio;
        if (r.getId() != null) {
            criterio = "el ID " + r.getId();
            cliente = clienteRepository.findById(r.getId()).orElse(null);
        } else if (noVacio(r.getCurp())) {
            criterio = "la CURP " + r.getCurp().toUpperCase(Locale.ROOT);
            cliente = clienteRepository.findByCurp(r.getCurp().trim().toUpperCase(Locale.ROOT)).orElse(null);
        } else if (noVacio(r.getRfc())) {
            criterio = "el RFC " + r.getRfc().toUpperCase(Locale.ROOT);
            cliente = clienteRepository.findByRfc(r.getRfc().trim().toUpperCase(Locale.ROOT)).orElse(null);
        } else if (noVacio(r.getCorreo())) {
            criterio = "el correo " + r.getCorreo();
            cliente = clienteRepository.findByCorreoIgnoreCase(r.getCorreo().trim()).orElse(null);
        } else {
            criterio = "la cuenta " + r.getNumeroCuenta();
            cliente = clienteRepository.buscarPorNumeroCuenta(r.getNumeroCuenta().trim()).orElse(null);
        }
        // Un cliente que no es dueño recibe "no encontrado" en vez de "prohibido" para no revelar datos ajenos.
        if (cliente == null || (!acceso.esEjecutivo(actor) && !cliente.getId().equals(actor.idCliente()))) {
            throw new ClienteNoEncontradoException(criterio);
        }
        return mapearCompleto(cliente);
    }

    @Transactional(readOnly = true)
    public List<ClienteResumenResponse> listarTodos(UsuarioAutenticado actor) {
        acceso.exigirEjecutivo(actor);
        return clienteRepository.findAll(Sort.by("id")).stream().map(ClienteMapper::resumen).toList();
    }

    @Transactional(readOnly = true)
    public PaginaResponse<ClienteResumenResponse> buscar(ClienteBusquedaRequest r, UsuarioAutenticado actor) {
        acceso.exigirEjecutivo(actor);
        Specification<Cliente> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (r.getActivo() != null) p.add(cb.equal(root.get("activo"), r.getActivo()));
            if (r.getFechaDesde() != null) p.add(cb.greaterThanOrEqualTo(root.get("fechaRegistro"), r.getFechaDesde().atStartOfDay()));
            if (r.getFechaHasta() != null) p.add(cb.lessThan(root.get("fechaRegistro"), r.getFechaHasta().plusDays(1).atStartOfDay()));
            if (noVacio(r.getTexto())) {
                String t = "%" + r.getTexto().trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), t),
                        cb.like(cb.lower(root.get("apellidoPaterno")), t),
                        cb.like(cb.lower(root.get("apellidoMaterno")), t),
                        cb.like(cb.lower(root.get("correo")), t),
                        cb.like(cb.lower(root.get("curp")), t),
                        cb.like(cb.lower(root.get("rfc")), t)));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
        Page<Cliente> page = clienteRepository.findAll(spec, PageRequest.of(r.getPagina(), r.getTamanoPagina(), Sort.by(Sort.Direction.DESC, "fechaRegistro")));
        return new PaginaResponse<>(r.getPagina(), r.getTamanoPagina(), page.getTotalElements(), page.getTotalPages(),
                page.getContent().stream().map(ClienteMapper::resumen).toList());
    }

    @Transactional(readOnly = true)
    public List<ClienteResumenResponse> activos(UsuarioAutenticado actor) {
        acceso.exigirEjecutivo(actor);
        return clienteRepository.findByActivoTrueOrderByIdAsc(PageRequest.of(0, 1000)).map(ClienteMapper::resumen).getContent();
    }

    // =====================================================================  4. Actualización

    @Transactional
    public ClienteResponse actualizar(ClienteActualizarRequest r, UsuarioAutenticado actor) {
        acceso.exigirPropioOEjecutivo(actor, r.getId());
        Cliente cliente = clienteRepository.findById(r.getId()).orElseThrow(() -> new ClienteNoEncontradoException("el ID " + r.getId()));
        if (!Boolean.TRUE.equals(cliente.getActivo())) {
            throw new NegocioException("El cliente está dado de baja; no se puede modificar su información");
        }
        if (r.getVersion() != null && !r.getVersion().equals(cliente.getVersion())) {
            throw new NegocioException("Otro usuario modificó este cliente mientras lo editabas. Recarga la información e intenta de nuevo.");
        }
        normalizar(r);
        Map<String, String> errores = validarDatos(r);
        // La CURP no cambia, así que los datos que la componen deben seguir coincidiendo con ella.
        IdentidadOficial.validarCurp(cliente.getCurp(), r.getFechaNacimiento(), Sexo.valueOf(r.getSexo()), r.getEntidadNacimiento(), r.getApellidoPaterno())
                .forEach((k, v) -> errores.putIfAbsent("fechaNacimiento", "Los datos no coinciden con la CURP registrada: " + v));
        if (!errores.isEmpty()) throw new ValidacionException(errores);

        if (!cliente.getCorreo().equalsIgnoreCase(r.getCorreo())) {
            if (clienteRepository.existsByCorreoIgnoreCaseAndIdNot(r.getCorreo(), cliente.getId())
                    || usuarioRepository.findByCorreoIgnoreCase(r.getCorreo()).filter(u -> u.getCliente() == null || !u.getCliente().getId().equals(cliente.getId())).isPresent()) {
                throw new CorreoDuplicadoException();
            }
        }
        aplicarDatos(cliente, r);
        aplicarDomicilio(cliente.getDomicilio(), r.getDomicilio());
        // El correo es el nombre de usuario: se mantiene sincronizado.
        usuarioRepository.findByClienteId(cliente.getId()).ifPresent(u -> u.setCorreo(cliente.getCorreo()));
        clienteRepository.saveAndFlush(cliente);
        notificaciones.enviarAvisoActualizacion(cliente.getCorreo(), cliente.getNombre());
        return mapearCompleto(cliente);
    }

    // =====================================================================  5. Baja lógica

    @Transactional
    public ClienteResponse darDeBaja(IdRequest r, UsuarioAutenticado actor) {
        acceso.exigirEjecutivo(actor);
        Cliente cliente = clienteRepository.findById(r.getId()).orElseThrow(() -> new ClienteNoEncontradoException("el ID " + r.getId()));
        if (!Boolean.TRUE.equals(cliente.getActivo())) {
            throw new NegocioException("El cliente ya estaba dado de baja");
        }
        LocalDateTime ahora = LocalDateTime.now();
        cliente.setActivo(false);
        cliente.setFechaBaja(ahora);
        cliente.setMotivoBaja(noVacio(r.getMotivo()) ? r.getMotivo().trim() : "Baja solicitada por el ejecutivo");
        // Solo los clientes activos pueden tener cuentas activas.
        cliente.getCuentas().forEach(c -> c.setEstatus(EstatusCuenta.INACTIVA));
        // Su usuario queda inactivo automáticamente y se cierran sus sesiones.
        usuarioRepository.findByClienteId(cliente.getId()).ifPresent(u -> {
            u.setActivo(false);
            sesionRepository.findByUsuarioIdAndActivaTrue(u.getId()).forEach(s -> {
                s.setActiva(false);
                s.setFechaCierre(ahora);
                s.setMotivoCierre("Tu cuenta fue dada de baja.");
            });
        });
        log.info("[ONBOARDING] Cliente {} dado de baja", cliente.getId());
        notificaciones.enviarAvisoBaja(cliente.getCorreo(), cliente.getNombre());
        return mapearCompleto(cliente);
    }

    // =====================================================================  validaciones de negocio

    /** Reglas que no puede expresar Bean Validation (catálogos y consistencia entre campos). */
    private Map<String, String> validarDatos(DatosClienteRequest r) {
        Map<String, String> e = new LinkedHashMap<>();
        if (r.getFechaNacimiento() != null) {
            int edad = Period.between(r.getFechaNacimiento(), LocalDate.now()).getYears();
            if (edad < 18) e.put("fechaNacimiento", "El cliente debe ser mayor de edad (18 años o más); tiene " + edad);
        }
        if (!catalogos.esPaisValido(r.getNacionalidad())) e.put("nacionalidad", "La nacionalidad no existe en el catálogo de países");
        // NE (nacido en el extranjero) se acepta también para mexicanos nacidos fuera del país.
        if (!catalogos.esEntidadValida(r.getEntidadNacimiento())) {
            e.put("entidadNacimiento", "La entidad de nacimiento no existe en el catálogo");
        }
        if (r.getTelefonoAlterno() != null && r.getTelefonoAlterno().equals(r.getTelefonoMovil())) {
            e.put("telefonoAlterno", "El teléfono alternativo debe ser distinto al móvil");
        }
        DomicilioRequest d = r.getDomicilio();
        if (!catalogos.esPaisValido(d.getPais())) e.put("domicilio.pais", "El país no existe en el catálogo");
        if ("MX".equals(d.getPais())) {
            if (catalogos.estadoPorNombre(d.getEstado()).isEmpty()) {
                e.put("domicilio.estado", "Selecciona un estado de la República del catálogo");
            } else {
                try {
                    var cp = catalogos.codigoPostal(d.getCodigoPostal());
                    if (cp.estado() != null && !CatalogoReferenciaService.normalizar(cp.estado()).equals(CatalogoReferenciaService.normalizar(d.getEstado()))) {
                        e.put("domicilio.codigoPostal", "El código postal " + d.getCodigoPostal() + " pertenece a " + cp.estado() + ", no a " + d.getEstado());
                    }
                } catch (RuntimeException noEncontrado) {
                    // CP no catalogado: se acepta el dato capturado manualmente.
                }
            }
        }
        CatalogoLaboral.sector(r.getSectorLaboral()).ifPresentOrElse(sector -> {
            if (!sector.tienePuesto(r.getOcupacion())) {
                e.put("ocupacion", "Selecciona un puesto del catálogo del sector " + sector.nombre());
            }
        }, () -> e.put("sectorLaboral", "El sector laboral no existe en el catálogo"));
        catalogos.rango(r.getRangoIngreso()).ifPresentOrElse(rango -> {
            if (r.getIngresoMensual() != null && (r.getIngresoMensual().compareTo(rango.minimo()) < 0 || r.getIngresoMensual().compareTo(rango.maximo()) > 0)) {
                e.put("ingresoMensual", "El ingreso no corresponde al rango seleccionado (" + rango.nombre() + ")");
            }
        }, () -> e.put("rangoIngreso", "El rango de ingreso no existe en el catálogo"));
        return e;
    }

    private void normalizar(DatosClienteRequest r) {
        r.setNombre(limpiar(r.getNombre()));
        r.setSegundoNombre(nullSiVacio(limpiar(r.getSegundoNombre())));
        r.setApellidoPaterno(limpiar(r.getApellidoPaterno()));
        r.setApellidoMaterno(limpiar(r.getApellidoMaterno()));
        r.setCorreo(r.getCorreo().trim().toLowerCase(Locale.ROOT));
        r.setTelefonoAlterno(nullSiVacio(r.getTelefonoAlterno()));
        r.setOcupacion(limpiar(r.getOcupacion()));
        r.setEmpresa(limpiar(r.getEmpresa()));
        DomicilioRequest d = r.getDomicilio();
        d.setCalle(limpiar(d.getCalle()));
        d.setNumeroExterior(limpiar(d.getNumeroExterior()).toUpperCase(Locale.ROOT));
        d.setNumeroInterior(nullSiVacio(limpiar(d.getNumeroInterior())));
        d.setColonia(limpiar(d.getColonia()));
        d.setMunicipio(limpiar(d.getMunicipio()));
        d.setEstado(catalogos.estadoPorNombre(d.getEstado()).map(CatalogoReferenciaService.Estado::nombre).orElse(limpiar(d.getEstado())));
    }

    private void aplicarDatos(Cliente c, DatosClienteRequest r) {
        c.setNombre(r.getNombre());
        c.setSegundoNombre(r.getSegundoNombre());
        c.setApellidoPaterno(r.getApellidoPaterno());
        c.setApellidoMaterno(r.getApellidoMaterno());
        c.setFechaNacimiento(r.getFechaNacimiento());
        c.setSexo(Sexo.valueOf(r.getSexo()));
        c.setNacionalidad(r.getNacionalidad());
        c.setEntidadNacimiento(r.getEntidadNacimiento());
        c.setEstadoCivil(EstadoCivil.valueOf(r.getEstadoCivil()));
        c.setCorreo(r.getCorreo());
        c.setTelefonoMovil(r.getTelefonoMovil());
        c.setTelefonoAlterno(r.getTelefonoAlterno());
        c.setSectorLaboral(r.getSectorLaboral());
        // Se guarda el nombre oficial del puesto tal como aparece en el catálogo.
        c.setOcupacion(CatalogoLaboral.sector(r.getSectorLaboral()).flatMap(s -> s.puestos().stream()
                .filter(p -> p.equalsIgnoreCase(r.getOcupacion().trim())).findFirst()).orElse(r.getOcupacion()));
        c.setEmpresa(r.getEmpresa());
        c.setIngresoMensual(r.getIngresoMensual());
        c.setRangoIngreso(r.getRangoIngreso());
    }

    private static void aplicarDomicilio(Domicilio d, DomicilioRequest r) {
        d.setCalle(r.getCalle());
        d.setNumeroExterior(r.getNumeroExterior());
        d.setNumeroInterior(r.getNumeroInterior());
        d.setColonia(r.getColonia());
        d.setMunicipio(r.getMunicipio());
        d.setEstado(r.getEstado());
        d.setCodigoPostal(r.getCodigoPostal());
        d.setPais(r.getPais());
    }

    /** Número de cuenta de 10 dígitos, único (se reintenta si ya existe; además hay restricción UNIQUE). */
    private String generarNumeroCuenta() {
        for (int i = 0; i < 20; i++) {
            String numero = String.valueOf(1_000_000_000L + (long) (random.nextDouble() * 8_999_999_999L));
            if (!cuentaRepository.existsByNumeroCuenta(numero)) return numero;
        }
        throw new IllegalStateException("No se pudo generar un número de cuenta único");
    }

    private ClienteResponse mapearCompleto(Cliente c) {
        Usuario u = usuarioRepository.findByClienteId(c.getId()).orElse(null);
        String rango = catalogos.rango(c.getRangoIngreso()).map(CatalogoReferenciaService.RangoIngreso::nombre).orElse(c.getRangoIngreso());
        return ClienteMapper.completo(c, u, rango);
    }

    private static String limpiar(String s) {
        return s == null ? null : s.trim().replaceAll("\\s+", " ");
    }

    private static String nullSiVacio(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static boolean noVacio(String s) {
        return s != null && !s.isBlank();
    }
}
